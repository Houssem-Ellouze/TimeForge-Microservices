package tn.esprit.notification_message_collaboration.Util;

import lombok.Data;

import java.util.List;

@Data
public class CreateGroupChatRequest {
    private String title;         // The title of the group chat
    private List<String> userIds; // List of user IDs to be added to the group chat
}