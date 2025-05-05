package tn.esprit.notification_message_collaboration.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Document(collection = "groupChats")
public class GroupChat {
    @Id
    private String id;
    private String title;
    private List<String> userIds; // Store user IDs from user microservice
    private List<String> messageIds; // Store message IDs referencing ChatMessage
    private ChatType chatType;

}
