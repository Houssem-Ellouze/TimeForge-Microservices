package tn.esprit.notification_message_collaboration.Events;

import lombok.AllArgsConstructor;
import lombok.Data;
import tn.esprit.notification_message_collaboration.model.ChatMessage;

@Data
@AllArgsConstructor
public class MessageSentEvent {
    private ChatMessage chatMessage; // The chat message being sent
}