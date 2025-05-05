package tn.esprit.notification_message_collaboration.Util;


import lombok.Data;

@Data
public class CreatePrivateChatRequest {
    private String title;         // The title of the group chat
    private String userId1;
    private String userId2;
}
