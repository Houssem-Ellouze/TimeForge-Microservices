package tn.esprit.notification_message_collaboration.Controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.notification_message_collaboration.model.Notification;
import tn.esprit.notification_message_collaboration.service.NotificationService;

import java.util.List;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    // Endpoint to get all notifications for a specific user
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Notification>> getAllNotificationsForUser(@PathVariable String userId) {
        List<Notification> notifications = notificationService.getAllNotificationsForUser(userId);
        return ResponseEntity.ok(notifications);
    }

    @GetMapping("/groupChatNotificationsForUser/{userId}")
    public ResponseEntity<List<Notification>> getGroupChatNotificationsForUser(@PathVariable String userId) {
        List<Notification> notifications = notificationService.getGroupChatNotificationsForUser(userId);
        return ResponseEntity.ok(notifications);
    }
}