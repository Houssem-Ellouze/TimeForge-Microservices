package tn.esprit.notification_message_collaboration.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.notification_message_collaboration.model.ChatType;
import tn.esprit.notification_message_collaboration.model.Notification;

import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    // Method to find notifications by group chat ID
    List<Notification> findByChatContextId(String chatContextId);

    // Method to find notifications by recipient user ID
    List<Notification> findByRecipient(String recipientId);

    // Method to find notifications for a specific recipient and chat type
    List<Notification> findByRecipientAndChatType(String recipientId, ChatType chatType);
}