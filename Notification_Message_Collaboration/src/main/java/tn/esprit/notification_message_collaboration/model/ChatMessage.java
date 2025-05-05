package tn.esprit.notification_message_collaboration.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Document(collection = "groupChatMessages")
public class ChatMessage {
    @Id
    private String id;
    private MessageType type;
    private String content;
    private String senderId;
    private LocalDateTime timestamp;
    private String groupChatId;
}
