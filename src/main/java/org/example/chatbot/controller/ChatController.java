package org.example.chatbot.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.example.chatbot.entity.ChatMessage;
import org.example.chatbot.entity.Conversation;
import org.example.chatbot.entity.User;
import org.example.chatbot.service.ChatService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/conversations")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    // Small DTOs for clean API requests/responses
    public record CreateConversationRequest(@NotBlank String title) {}
    public record SendMessageRequest(@NotBlank String content) {}
    public record ConversationResponse(Long id, String title, LocalDateTime updatedAt) {}
    public record MessageResponse(Long id, String role, String content, LocalDateTime createdAt) {}
    public record SendMessageResponse(String reply) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationResponse createConversation(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateConversationRequest request) {
        Conversation saved = chatService.createConversation(user.getId(), request.title());
        return new ConversationResponse(saved.getId(), saved.getTitle(), saved.getUpdatedAt());
    }

    @GetMapping
    public List<ConversationResponse> getConversations(@AuthenticationPrincipal User user) {
        return chatService.getUserConversations(user.getId()).stream()
                .map(c -> new ConversationResponse(c.getId(), c.getTitle(), c.getUpdatedAt()))
                .toList();
    }

    @PostMapping("/{conversationId}/messages")
    public SendMessageResponse sendMessage(
            @AuthenticationPrincipal User user,
            @PathVariable Long conversationId,
            @Valid @RequestBody SendMessageRequest request) {
        String reply = chatService.sendMessage(user.getId(), conversationId, request.content());
        return new SendMessageResponse(reply);
    }

    @GetMapping("/{conversationId}/messages")
    public List<MessageResponse> getMessages(
            @AuthenticationPrincipal User user,
            @PathVariable Long conversationId) {
        return chatService.getConversationMessages(user.getId(), conversationId).stream()
                .map(m -> new MessageResponse(m.getId(), m.getRole().name(), m.getContent(), m.getCreatedAt()))
                .toList();
    }

    @DeleteMapping("/{conversationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteConversation(
            @AuthenticationPrincipal User user,
            @PathVariable Long conversationId) {
        chatService.deleteConversation(user.getId(), conversationId);
    }
}
