package tn.esprit.project_task.integration;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Événement déjà traité (inbox) : l'eventId sert de clé primaire, un doublon est donc refusé par la base. */
@Document("processed_events")
public record ProcessedEvent(@Id String eventId, String type,
                             @Indexed(expireAfterSeconds = 90 * 24 * 3600) Instant processedAt) {
}
