package tn.esprit.project_task.integration;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Pattern "transactional outbox" : au lieu de publier sur RabbitMQ pendant la transaction (double écriture :
 * l'une peut réussir et l'autre échouer), on enregistre l'événement dans la base, dans la MÊME transaction.
 * Le relais le publie ensuite ; si le projet n'est pas enregistré, l'événement non plus.
 */
@Component
public class Outbox {

    private final MongoTemplate mongo;
    private final ObjectMapper json;

    public Outbox(MongoTemplate mongo, ObjectMapper json) {
        this.mongo = mongo;
        this.json = json;
    }

    public String add(String type, Object data) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Un événement s'écrit dans la transaction du changement qu'il décrit");
        }
        String eventId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        ObjectNode envelope = json.createObjectNode()
                .put("eventId", eventId)
                .put("type", type)
                .put("occurredAt", now.toString());
        envelope.set("data", json.valueToTree(data));
        try {
            mongo.insert(new OutboxEvent(eventId, type, json.writeValueAsString(envelope), now, null, 0, now, null));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Événement non sérialisable : " + type, e);
        }
        return eventId;
    }
}
