package tn.esprit.project_task.integration;

import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologie RabbitMQ partagée par la plateforme : un échange "topic" d'événements versionnés, et pour chaque
 * consommateur sa propre file avec sa file de lettres mortes. Ce service consomme les demandes de tâche venues
 * du chat ; il déclare donc sa file (déclaration idempotente : mêmes arguments que le service de collaboration).
 */
@Slf4j
@Configuration
public class EventTopology {

    public static final String EVENTS_EXCHANGE = "timeforge.events";
    public static final String DEAD_LETTER_EXCHANGE = "timeforge.events.dlx";
    public static final String TASK_REQUESTS_QUEUE = "projects.task-requests";
    public static final String TASK_REQUESTS_DLQ = TASK_REQUESTS_QUEUE + ".dlq";

    @Bean
    Declarables projectEventDeclarables() {
        TopicExchange events = new TopicExchange(EVENTS_EXCHANGE, true, false);
        DirectExchange deadLetters = new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
        Queue taskRequests = QueueBuilder.durable(TASK_REQUESTS_QUEUE)
                .withArguments(Map.of(
                        "x-dead-letter-exchange", DEAD_LETTER_EXCHANGE,
                        "x-dead-letter-routing-key", TASK_REQUESTS_DLQ))
                .build();
        Queue taskRequestsDlq = QueueBuilder.durable(TASK_REQUESTS_DLQ).build();
        Binding subscribe = BindingBuilder.bind(taskRequests).to(events).with("collaboration.task-requested.*");
        Binding deadLetter = BindingBuilder.bind(taskRequestsDlq).to(deadLetters).with(TASK_REQUESTS_DLQ);
        return new Declarables(events, deadLetters, taskRequests, taskRequestsDlq, subscribe, deadLetter);
    }

    /** Spring AMQP se connecte paresseusement : on déclare la topologie dès le démarrage. */
    @Bean
    ApplicationRunner declareEventTopology(AmqpAdmin admin) {
        return args -> {
            try {
                admin.initialize();
            } catch (AmqpException e) {
                log.warn("RabbitMQ indisponible au démarrage : topologie déclarée à la reconnexion ({})",
                        e.getClass().getSimpleName());
            }
        };
    }
}
