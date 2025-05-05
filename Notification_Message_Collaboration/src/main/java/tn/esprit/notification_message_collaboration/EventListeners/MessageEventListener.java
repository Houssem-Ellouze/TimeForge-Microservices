package tn.esprit.notification_message_collaboration.EventListeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Component;
import tn.esprit.notification_message_collaboration.Events.MessageSentEvent;
import tn.esprit.notification_message_collaboration.model.ChatMessage;

@Component
public class MessageEventListener {

    @Autowired
    private SimpMessageSendingOperations messagingTemplate;

    @EventListener
    public void handleMessageSent(MessageSentEvent event) {
        ChatMessage chatMessage = event.getChatMessage();

        // Send the chat message to the appropriate group chat topic
        messagingTemplate.convertAndSend("/topic/public", chatMessage);
    }
}