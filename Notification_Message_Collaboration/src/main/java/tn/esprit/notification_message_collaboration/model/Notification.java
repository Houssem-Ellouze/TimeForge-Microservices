package tn.esprit.notification_message_collaboration.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "notifications")
public class Notification {
    @Id
    private String id;
    private String recipient; // ID of the user who should receive the notification
    private String sender;    // ID of the user who sent the message
    private String content;   // The content of the notification
    private LocalDateTime timestamp; // When the notification was created
    private String chatContextId; // Represents either groupId or userId depending on the context
    private ChatType chatType; // Enum to differentiate between GROUP and PRIVATE chat contexts
}

