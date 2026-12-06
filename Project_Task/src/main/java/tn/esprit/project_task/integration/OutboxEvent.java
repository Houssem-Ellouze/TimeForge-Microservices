package tn.esprit.project_task.integration;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Événement à publier, écrit dans la même transaction que le changement qu'il décrit. */
@Document("outbox")
@CompoundIndex(name = "pending", def = "{'publishedAt': 1, 'nextAttemptAt': 1, 'createdAt': 1}")
public record OutboxEvent(
        @Id String eventId,
        String type,
        String payload,
        Instant createdAt,
        @Indexed(expireAfterSeconds = 7 * 24 * 3600) Instant publishedAt,
        int attempts,
        Instant nextAttemptAt,
        String lastError) {
}
