package tn.esprit.notification_message_collaboration.Controller;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import tn.esprit.notification_message_collaboration.Events.MessageSentEvent;
import tn.esprit.notification_message_collaboration.Util.CreateGroupChatRequest;
import tn.esprit.notification_message_collaboration.Util.CreatePrivateChatRequest;
import tn.esprit.notification_message_collaboration.model.ChatMessage;
import tn.esprit.notification_message_collaboration.model.GroupChat;
import tn.esprit.notification_message_collaboration.model.User;
import tn.esprit.notification_message_collaboration.repository.ChatMessageRepository;
import tn.esprit.notification_message_collaboration.repository.UserRepository;
import tn.esprit.notification_message_collaboration.service.GroupChatService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/groupchat")
@RequiredArgsConstructor
public class GroupChatController {

    @Autowired
    private GroupChatService groupChatService;
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private final SimpMessagingTemplate messagingTemplate;
    @Autowired
    private UserRepository userRepository;


    // Endpoint to send messages to a group chat via WebSocket
    @PostMapping("/sendMessage/{groupChatId}/{senderId}")
    public ResponseEntity<ChatMessage> sendMessage(
            @RequestBody ChatMessage chatMessage,
            @PathVariable String groupChatId,
            @PathVariable String senderId
    ) {
        chatMessage.setGroupChatId(groupChatId);
        chatMessage.setSenderId(senderId);
        chatMessage.setTimestamp(LocalDateTime.now());

        // Save the message to MongoDB
        chatMessageRepository.save(chatMessage);

        // Persist the message in the group chat context
        groupChatService.addMessageToGroupChat(groupChatId, chatMessage);

        // Publish event (if you want)
        eventPublisher.publishEvent(new MessageSentEvent(chatMessage));

        // Notify other members except the sender
        groupChatService.notifyGroupMembers(groupChatId, senderId, chatMessage);

        // 🧠 VERY IMPORTANT: Broadcast message through WebSocket
        messagingTemplate.convertAndSend(
                "/topic/group." + groupChatId,
                chatMessage
        );

        return ResponseEntity.ok(chatMessage);
    }

    // Endpoint to add a user to the WebSocket session
    @MessageMapping("/addUser")
    @SendTo("/topic/public")
    public ChatMessage addUser(
            @Payload ChatMessage chatMessage,
            SimpMessageHeaderAccessor headerAccessor
    ) {
        // Add username in WebSocket session
        headerAccessor.getSessionAttributes().put("name", chatMessage.getSenderId());
        return chatMessage;
    }

    // Endpoint to add a user to an existing group chat
    @PostMapping("/addUserToGroupChat/{groupChatId}")
    public ResponseEntity<String> addUserToGroupChat(@PathVariable String groupChatId, @RequestBody String userId) {
        if (groupChatService.addUserToGroupChat(groupChatId, userId)) {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("User already in group chat or group chat not found");
        }
    }

    // Endpoint to retrieve a list of users in a specific group chat
    @GetMapping("/getUserIdsFromGroupChat/{groupChatId}")
    public ResponseEntity<List<String>> getUserIdsFromGroupChat(@PathVariable String groupChatId) {
        List<String> userIds = groupChatService.getUserIdsFromGroupChat(groupChatId);
        return userIds != null ? ResponseEntity.ok(userIds) : ResponseEntity.notFound().build();
    }

    // Endpoint to create a new group chat
    @PostMapping("/createGroupChat")
    public ResponseEntity<GroupChat> createGroupChat(@RequestBody CreateGroupChatRequest request) {
        // Use title and userIds from the request body to create a new group chat
        GroupChat newGroupChat = groupChatService.createGroupChat( request.getUserIds(),request.getTitle());
        return ResponseEntity.status(HttpStatus.CREATED).body(newGroupChat);
    }

    // Endpoint to get details of a specific group chat by ID
    @GetMapping("/getGroupChatById/{id}")
    public ResponseEntity<GroupChat> getGroupChatById(@PathVariable String id) {
        return groupChatService.getGroupChatById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Endpoint to get group chats by user ID
    @GetMapping("/GroupChatsByUserId/{userId}")
    public ResponseEntity<List<GroupChat>> getGroupChatsByUserId(@PathVariable String userId) {
        List<GroupChat> groupChats = groupChatService.getGroupChatsByUserId(userId);
        return ResponseEntity.ok(groupChats);
    }

    // Endpoint to get messages for a specific group chat
    @GetMapping("/ChatMessagesByGroupChat/{groupChatId}")
    public ResponseEntity<List<ChatMessage>> getChatMessagesByGroupChat(@PathVariable String groupChatId) {
        GroupChat groupChat = groupChatService.getGroupChatById(groupChatId) // You will implement this method
                .orElseThrow(() -> new RuntimeException("Group chat not found")); // Handle not found

        List<ChatMessage> messages = groupChatService.getChatMessagesByGroupChat(groupChat);
        return ResponseEntity.ok(messages);
    }

    @DeleteMapping("/deleteGroupChat/{groupChatId}")
    public ResponseEntity<Void> deleteGroupChat(@PathVariable String groupChatId) {
        groupChatService.deleteGroupChat(groupChatId); // Call service method to delete the group chat and its messages
        return ResponseEntity.noContent().build(); // Return 204 No Content on successful deletion
    }

    @GetMapping("/usersNotInGroupChat/{groupChatId}")
    public ResponseEntity<List<User>> getAllUsersExceptInGroupChat(@PathVariable String groupChatId) {
        List<User> users = groupChatService.getAllUsersExceptInGroupChat(groupChatId);
        return ResponseEntity.ok(users);
    }


    @GetMapping("/username/{userId}")
    public String getUsername(@PathVariable String userId){
        User user = userRepository.findById(userId).orElse(null);
        return user.getName();
    }

    // Endpoint to create a new private chat
    @PostMapping("/createPrivateChat")
    public ResponseEntity<String> createPrivateChat(@RequestBody CreatePrivateChatRequest request) {
        // Use title and userIds from the request body to create a new group chat
        String chatId = groupChatService.createPrivateChat( request.getUserId1(),request.getUserId2(),request.getTitle());
        return ResponseEntity.status(HttpStatus.CREATED).body(chatId);
    }
}