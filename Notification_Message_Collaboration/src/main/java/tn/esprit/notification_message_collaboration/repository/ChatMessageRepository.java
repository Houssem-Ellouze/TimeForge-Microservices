package tn.esprit.notification_message_collaboration.repository;


import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.notification_message_collaboration.model.ChatMessage;

import java.util.List;

public interface ChatMessageRepository extends MongoRepository<ChatMessage, String> {

}
