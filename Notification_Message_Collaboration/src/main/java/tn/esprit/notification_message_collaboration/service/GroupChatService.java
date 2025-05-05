package tn.esprit.notification_message_collaboration.service;



import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Service;
import tn.esprit.notification_message_collaboration.model.*;
import tn.esprit.notification_message_collaboration.repository.ChatMessageRepository;
import tn.esprit.notification_message_collaboration.repository.GroupChatRepository;
import tn.esprit.notification_message_collaboration.repository.NotificationRepository;
import tn.esprit.notification_message_collaboration.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class GroupChatService {

    @Autowired
    private GroupChatRepository groupChatRepository;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ChatMessageRepository chatMessageRepository;
    @Autowired
    private SimpMessageSendingOperations messagingTemplate;

    public GroupChat createGroupChat(List<String> userIds,String title) {
        GroupChat groupChat = new GroupChat();
        groupChat.setTitle(title);  // Set the title for the group chat
        groupChat.setUserIds(userIds); // Set the user IDs for the group chat
        groupChat.setMessageIds(new ArrayList<>()); // Initialize the messages list
        groupChat.setChatType(ChatType.GROUP);
        return groupChatRepository.save(groupChat); // Save to the database
    }

    public String  createPrivateChat(String userId1,String userId2,String title) {
        List<GroupChat> existingChats = groupChatRepository.findPrivateChatBetweenUsers(userId1, userId2);
        if (existingChats != null && !existingChats.isEmpty()) {
            // Return the existing chat ID
            return existingChats.get(0).getId();
        }
        // Create a new chat
        GroupChat newChat = new GroupChat();
        newChat.setTitle(title);
        newChat.setUserIds(Arrays.asList(userId1, userId2));
        newChat.setMessageIds(new ArrayList<>());
        newChat.setChatType(ChatType.PRIVATE);
        GroupChat savedChat = groupChatRepository.save(newChat);
        return savedChat.getId(); // Return the new chat ID
    }

    public Optional<GroupChat> getGroupChatById(String groupChatId) {
        return groupChatRepository.findById(groupChatId);
    }

    public boolean addUserToGroupChat(String groupChatId, String userId) {
        Optional<GroupChat> groupChatOpt = groupChatRepository.findById(groupChatId);
        if (groupChatOpt.isPresent() && !groupChatOpt.get().getUserIds().contains(userId)) {
            GroupChat groupChat = groupChatOpt.get();
            groupChat.getUserIds().add(userId);
            groupChatRepository.save(groupChat);
            return true;
        }
        return false; // Group chat not found or user already exists
    }

    public List<String> getUserIdsFromGroupChat(String groupChatId) {
        return groupChatRepository.findById(groupChatId)
                .map(GroupChat::getUserIds)
                .orElse(null); // Return null if not found
    }

    public void addMessageToGroupChat(String groupChatId, ChatMessage message) {
        Optional<GroupChat> groupChatOpt = groupChatRepository.findById(groupChatId);
        if (groupChatOpt.isPresent()) {
            GroupChat groupChat = groupChatOpt.get();
            message.setTimestamp(LocalDateTime.now());
            groupChat.getMessageIds().add(message.getId()); // Add message
            groupChatRepository.save(groupChat);
        }
    }
    public void notifyGroupMembers(String groupId, String senderId, ChatMessage message) {
        List<String> userIds = getUserIdsFromGroupChat(groupId);

        // Optionally, fetch sender's name if you have a method available
        User sender = userRepository.findById(senderId).orElse(null);
        GroupChat groupChat = groupChatRepository.findById(groupId).orElse(null);
        String groupChatTitle = groupChat.getTitle();
        for (String userId : userIds) {
            if (!userId.equals(senderId)) { // Exclude the sender
                // Create a notification object
                Notification notification = Notification.builder()
                        .recipient(userId)
                        .sender(senderId)
                        .content(String.format("%s: %s", groupChatTitle, message.getContent())) // Use sender's name
                        .timestamp(LocalDateTime.now())
                        .chatContextId(groupId) // Context could be group chat ID here
                        .chatType(ChatType.GROUP) // Indicate that this is a group chat notification
                        .build();

                try {
                    // Save the notification to MongoDB
                    notificationRepository.save(notification);

                    // Send the notification to the group chat topic
                    messagingTemplate.convertAndSend("/topic/notification." + userId, notification);
                    log.info("Notification sent to user {}: {}", userId, notification.getContent());

                } catch (Exception e) {
                    log.error("Failed to send notification for user {}: {}", userId, e.getMessage());
                }
            }
        }
    }

    // Method to get group chats for a specific user ID
    public List<GroupChat> getGroupChatsByUserId(String userId) {
        return groupChatRepository.findByUserIdsContains(userId);
    }

    // Method to get chat messages for a specific GroupChat
    public List<ChatMessage> getChatMessagesByGroupChat(GroupChat groupChat) {
        // Fetch message IDs stored in the group chat object
        List<String> messageIds = groupChat.getMessageIds();

        // Retrieve the ChatMessage objects using the IDs
        return chatMessageRepository.findAllById(messageIds);
    }

    public void deleteGroupChat(String groupChatId) {
        // Fetch the group chat to get the message IDs
        GroupChat groupChat = groupChatRepository.findById(groupChatId)
                .orElseThrow(() -> new RuntimeException("Group chat not found")); // Handle case where the group chat does not exist

        // Fetch and delete all messages associated with the group chat
        List<String> messageIds = groupChat.getMessageIds();
        chatMessageRepository.deleteAllById(messageIds); // Delete all messages with these IDs

        // Finally, delete the group chat itself
        groupChatRepository.delete(groupChat);
    }


    public List<User> getAllUsersExceptInGroupChat(String groupChatId) {
        // Fetch the specified group chat by ID
        GroupChat groupChat = groupChatRepository.findById(groupChatId)
                .orElseThrow(() -> new IllegalArgumentException("Group chat not found"));

        // Extract user IDs from the group chat
        List<String> userIdsInGroupChat = groupChat.getUserIds();

        // Fetch all users and filter out those in the group chat
        return userRepository.findAll().stream()
                .filter(user -> !userIdsInGroupChat.contains(user.getId()))
                .collect(Collectors.toList());
    }


}