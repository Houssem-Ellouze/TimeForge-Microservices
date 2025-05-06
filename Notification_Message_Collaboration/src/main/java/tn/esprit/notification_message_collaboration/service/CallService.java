package tn.esprit.notification_message_collaboration.service;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
@Service
public class CallService {

    private final SimpMessagingTemplate messagingTemplate;

    @Autowired
    public CallService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }



}