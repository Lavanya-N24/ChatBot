package org.example.chatbot.service;

import org.example.chatbot.entity.ChatMessage;
import org.example.chatbot.entity.Conversation;
import org.example.chatbot.entity.MessageRole;
import org.example.chatbot.entity.User;
import org.example.chatbot.repository.ChatMessageRepository;
import org.example.chatbot.repository.ConversationRepository;
import org.example.chatbot.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final ChatMessageRepository chatMessageRepository;
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;

    public ChatService(ChatMessageRepository chatMessageRepository,
                       ConversationRepository conversationRepository,
                       UserRepository userRepository) {
        this.chatMessageRepository = chatMessageRepository;
        this.conversationRepository = conversationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Conversation createConversation(Long userId, String title) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Conversation conversation = new Conversation(user, title);
        return conversationRepository.save(conversation);
    }

    public List<Conversation> getUserConversations(Long userId) {
        return conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId);
    }

    @Transactional
    public String sendMessage(Long userId, Long conversationId, String content) {
        // Ownership check: fails with 404 if conversation doesn't exist OR belongs to another user
        Conversation conversation = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

        // 1. Save the USER message
        ChatMessage userMessage = new ChatMessage(conversation, MessageRole.USER, content);
        chatMessageRepository.save(userMessage);

        // 2. Generate response (still echo for today; Day 3 connects the real AI!)
        String aiReply = "You said: " + content;

        // 3. Save the ASSISTANT message
        ChatMessage assistantMessage = new ChatMessage(conversation, MessageRole.ASSISTANT, aiReply);
        chatMessageRepository.save(assistantMessage);

        // 4. Bump updatedAt so this chat moves to the top of the sidebar
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationRepository.save(conversation);

        log.info("Saved message pair in conversation {}", conversationId);
        return aiReply;
    }

    public List<ChatMessage> getConversationMessages(Long userId, Long conversationId) {
        // Ownership check first
        conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

        return chatMessageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
    }

    @Transactional
    public void deleteConversation(Long userId, Long conversationId) {
        Conversation conversation = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

        conversationRepository.delete(conversation);
    }
}
