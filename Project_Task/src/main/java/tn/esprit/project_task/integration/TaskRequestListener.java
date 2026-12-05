package tn.esprit.project_task.integration;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mongodb.DBRef;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tn.esprit.project_task.entity.Project;
import tn.esprit.project_task.entity.Task;

/**
 * Transforme un message du chat en tâche du projet ("collaboration.task-requested.v1").
 *
 * <p>Livraison "au moins une fois" : le même événement peut arriver deux fois (republication après un arrêt,
 * nouvelle tentative). La tâche et la trace de l'événement sont écrites dans une même transaction, et l'eventId
 * est la clé de la trace : un doublon est refusé par la base, il n'y a jamais deux tâches pour un message.
 */
@Slf4j
@Component
public class TaskRequestListener {

    static final String TASK_REQUESTED = "collaboration.task-requested.v1";
    private static final Pattern EVENT_ID = Pattern.compile("[A-Za-z0-9-]{1,64}");
    /** Limite du champ "name" d'une tâche dans ce service. */
    private static final int NAME_MAX = 20;

    private final ObjectMapper json;
    private final MongoTemplate mongo;
    private final TransactionTemplate transaction;

    public TaskRequestListener(ObjectMapper json, MongoTemplate mongo, TransactionTemplate transaction) {
        this.json = json;
        this.mongo = mongo;
        this.transaction = transaction;
    }

    @RabbitListener(queues = EventTopology.TASK_REQUESTS_QUEUE)
    void onMessage(Message message) {
        JsonNode event = parse(message);
        String eventId = text(event, "eventId");
        String type = text(event, "type");
        if (eventId == null || !EVENT_ID.matcher(eventId).matches()) {
            throw new AmqpRejectAndDontRequeueException("eventId invalide"); // file des lettres mortes
        }
        if (!TASK_REQUESTED.equals(type)) {
            // Lecteur tolérant : une autre version n'est pas une erreur, elle n'est simplement pas pour nous.
            log.info("Événement {} de type {} ignoré", eventId, type);
            return;
        }
        if (mongo.exists(Query.query(Criteria.where("_id").is(eventId)), ProcessedEvent.class)) {
            log.info("Événement {} déjà traité : ignoré", eventId);
            return;
        }
        JsonNode data = event.path("data");
        String projectId = text(data, "projectId");
        String title = text(data, "title");
        String requestedBy = text(data, "requestedBy");
        String messageId = text(data, "messageId");
        if (projectId == null || title == null || requestedBy == null || messageId == null) {
            throw new AmqpRejectAndDontRequeueException("Champ obligatoire manquant dans " + eventId);
        }
        String description = text(data, "description");
        try {
            transaction.executeWithoutResult(status -> {
                mongo.insert(new ProcessedEvent(eventId, type, Instant.now()));
                createTask(projectId, title, description == null ? title : description, requestedBy, messageId);
            });
            log.info("Tâche créée depuis l'événement {}", eventId);
        } catch (DuplicateKeyException alreadyProcessed) {
            log.info("Événement {} traité en parallèle : ignoré", eventId);
        }
    }

    private void createTask(String projectId, String title, String description, String requestedBy, String messageId) {
        Project project = mongo.findById(projectId, Project.class);
        if (project == null) {
            // Projet supprimé entre-temps : réessayer ne changera rien, le message part en lettres mortes.
            throw new AmqpRejectAndDontRequeueException("Projet introuvable : " + projectId);
        }
        Task task = new Task();
        task.setName(title.length() <= NAME_MAX ? title : title.substring(0, NAME_MAX - 1) + "…");
        task.setDescription(description);
        task.setCreatedAt(new java.util.Date());
        task.setProject(project);
        List<String> history = new ArrayList<>();
        history.add("Créée depuis le message " + messageId + " du chat, à la demande de " + requestedBy);
        task.setHistory(history);
        Task saved = mongo.insert(task);
        mongo.updateFirst(Query.query(Criteria.where("_id").is(projectId)),
                new Update().push("tasks", new DBRef("tasks", new ObjectId(saved.get_id()))), Project.class);
    }

    private JsonNode parse(Message message) {
        try {
            return json.readTree(message.getBody());
        } catch (IOException e) {
            throw new AmqpRejectAndDontRequeueException("JSON illisible", e);
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isTextual() && !value.asText().isBlank() ? value.asText() : null;
    }
}
