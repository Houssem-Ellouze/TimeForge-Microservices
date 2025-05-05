package tn.esprit.notification_message_collaboration.config;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import tn.esprit.notification_message_collaboration.model.ChatMessage;
import tn.esprit.notification_message_collaboration.model.MessageType;
import tn.esprit.notification_message_collaboration.model.User;
import tn.esprit.notification_message_collaboration.repository.UserRepository;

@Component
@Slf4j
@RequiredArgsConstructor
public class WebSocketEventListener {

    @Autowired
    private UserRepository userRepository;

    private final SimpMessageSendingOperations messagingTemplate;

    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String username = (String) headerAccessor.getSessionAttributes().get("name"); // Fetch the username from session

        // Proceed only if username is not null
        if (username != null) {
            log.info("User disconnected: {}", username);

            // Fetch the user based on username
            User user = userRepository.findByName(username); // Assuming this method exists in the user repository

            // Check if the user exists to avoid NullPointerException
            if (user != null) {
                var chatMessage = ChatMessage.builder()
                        .type(MessageType.LEAVE)
                        .senderId(user.getId()) // Use the user ID
                        .content(username + " has left the chat.") // Message content
                        .build();

                // Send a leave notification to the public topic (or a group-specific topic if applicable)
                messagingTemplate.convertAndSend("/topic/public", chatMessage);
            } else {
                log.warn("User not found for username: {}", username);
            }
        } else {
            log.warn("Username is null for a disconnected session.");
        }
    }

    @EventListener
    public void handleWebSocketConnectListener(SessionConnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String username = (String) headerAccessor.getSessionAttributes().get("name"); // Fetch the username from the session

        // Proceed only if username is not null
        if (username != null) {
            log.info("User connected: {}", username);

            // Fetch the user based on username to retrieve the userId; assuming userRepository is available.
            User user = userRepository.findByName(username); // Ensure this method exists in the user repository

            // Check if the user exists to avoid NullPointerException
            if (user != null) {
                var chatMessage = ChatMessage.builder()
                        .type(MessageType.JOIN)
                        .senderId(user.getId()) // Use the user ID instead of the username
                        .content(username + " has joined the chat.")
                        .build();

                // Send a join notification to the public topic (or a specific group topic if applicable)
                messagingTemplate.convertAndSend("/topic/public", chatMessage);
            } else {
                log.warn("User not found for username: {}", username); // Log warning if user not found
            }
        } else {
            log.warn("Username is null for a connected session."); // Log warning if username is null
        }
    }
}
