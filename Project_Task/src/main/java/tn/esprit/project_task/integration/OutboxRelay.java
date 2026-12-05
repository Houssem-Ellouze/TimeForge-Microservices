package tn.esprit.project_task.integration;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Publie les événements de l'outbox, dans l'ordre, avec confirmation du broker. Garantie "au moins une fois" :
 * un événement confirmé puis non marqué (arrêt brutal) sera republié ; les consommateurs dédoublonnent par eventId.
 */
@Slf4j
@Component
public class OutboxRelay {

    private static final Duration CONFIRM_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration MAX_BACKOFF = Duration.ofMinutes(1);

    private final MongoTemplate mongo;
    private final RabbitTemplate rabbit;

    public OutboxRelay(MongoTemplate mongo, RabbitTemplate rabbit) {
        this.mongo = mongo;
        this.rabbit = rabbit;
    }

    @Scheduled(fixedDelayString = "${projects.outbox.relay-interval-ms:1000}")
    public synchronized void publishPending() {
        Instant now = Instant.now();
        Query pending = Query.query(Criteria.where("publishedAt").is(null).and("nextAttemptAt").lte(now))
                .with(Sort.by("createdAt")).limit(50);
        List<OutboxEvent> batch = mongo.find(pending, OutboxEvent.class);
        for (OutboxEvent event : batch) {
            try {
                send(event);
                mongo.updateFirst(Query.query(Criteria.where("_id").is(event.eventId())),
                        new Update().set("publishedAt", Instant.now()), OutboxEvent.class);
            } catch (Exception e) {
                postpone(event, e);
                return; // l'ordre compte (créé avant supprimé) : on ne double pas un événement en échec
            }
        }
    }

    private void send(OutboxEvent event) throws Exception {
        Message message = MessageBuilder.withBody(event.payload().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding(StandardCharsets.UTF_8.name())
                .setMessageId(event.eventId())
                .setType(event.type())
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .build();
        CorrelationData correlation = new CorrelationData(event.eventId());
        rabbit.send(EventTopology.EVENTS_EXCHANGE, event.type(), message, correlation);
        CorrelationData.Confirm confirm = correlation.getFuture().get(CONFIRM_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        ReturnedMessage returned = correlation.getReturned();
        if (returned != null) {
            throw new IllegalStateException("Aucune file pour " + event.type() + " (" + returned.getReplyText() + ")");
        }
        if (!confirm.isAck()) {
            throw new IllegalStateException("Refusé par le broker : " + confirm.getReason());
        }
    }

    private void postpone(OutboxEvent event, Exception error) {
        int attempts = event.attempts() + 1;
        long delay = Math.min(1L << Math.min(attempts, 16), MAX_BACKOFF.toSeconds());
        mongo.updateFirst(Query.query(Criteria.where("_id").is(event.eventId())), new Update()
                .set("attempts", attempts)
                .set("nextAttemptAt", Instant.now().plusSeconds(delay))
                .set("lastError", error.getClass().getSimpleName() + ": " + error.getMessage()), OutboxEvent.class);
        log.warn("Publication de {} ({}) reportée de {} s, tentative {}", event.eventId(), event.type(), delay, attempts);
    }
}
