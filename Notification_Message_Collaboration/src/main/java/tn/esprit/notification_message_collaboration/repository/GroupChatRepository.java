package tn.esprit.notification_message_collaboration.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import tn.esprit.notification_message_collaboration.model.GroupChat;

import java.util.List;

public interface GroupChatRepository extends MongoRepository<GroupChat, String> {

    // Find a private chat that contains both users (regardless of order)
    @Query("{ 'chatType': 'PRIVATE', 'userIds': { $all: [?0, ?1] } }")
    List<GroupChat> findPrivateChatBetweenUsers(String userId1, String userId2);


    List<GroupChat> findByUserIdsContains(String userId);
}
