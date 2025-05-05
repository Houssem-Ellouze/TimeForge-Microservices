package tn.esprit.notification_message_collaboration.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.esprit.notification_message_collaboration.model.ChatType;
import tn.esprit.notification_message_collaboration.model.Notification;
import tn.esprit.notification_message_collaboration.repository.NotificationRepository;

import java.util.List;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    // Get all notifications for a specific user
    public List<Notification> getAllNotificationsForUser(String userId) {
        return notificationRepository.findByRecipient(userId); // Retrieve notifications for the specified user
    }

    // Get notifications for a specific group chat and user
    public List<Notification> getGroupChatNotificationsForUser(String groupChatId, String userId) {
        // First retrieve notifications for the group chat
        List<Notification> groupChatNotifications = notificationRepository.findByChatContextId(groupChatId);
        // Filter notifications to include only those for the specified user
        return groupChatNotifications.stream()
                .filter(notification -> notification.getRecipient().equals(userId))
                .toList(); // Collect filtered notifications
    }

    // Get all notifications of type Group for a specific user
    public List<Notification> getGroupChatNotificationsForUser(String userId) {
        return notificationRepository.findByRecipientAndChatType(userId, ChatType.GROUP);
    }
}