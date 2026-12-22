package com.k955.subnet.controller;

import com.k955.subnet.dtos.Message.MessageRequest;
import com.k955.subnet.dtos.Message.UpdateMessageRequest;
import com.k955.subnet.dtos.MessageReaction.MessageReactionRequest;
import com.k955.subnet.service.MessageService;
import com.k955.subnet.service.PinnedMessageService;
import com.k955.subnet.dtos.Message.ChatMessageEvent;
import com.k955.subnet.repository.UserRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.UUID;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {

    private final MessageService messageService;
    private final PinnedMessageService pinnedMessageService;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ConcurrentMap<String, Long> typingUpdates = new ConcurrentHashMap<>();

    @MessageMapping("/channels/{channelId}/messages")
    public void sendMessage(@DestinationVariable UUID channelId, @Valid @Payload MessageRequest request, Principal principal) {
        messageService.sendMessageFromWebSocket(channelId, request, principal.getName());
    }

    @MessageMapping("/channels/{channelId}/messages/{messageId}/replies")
    public void replyToMessage(@DestinationVariable UUID channelId, @DestinationVariable UUID messageId,
                               @Valid @Payload MessageRequest request, Principal principal) {
        messageService.replyToMessageFromWebSocket(channelId, messageId, request, principal.getName());
    }

    @MessageMapping("/channels/{channelId}/messages/{messageId}/edit")
    public void updateMessage(@DestinationVariable UUID channelId, @DestinationVariable UUID messageId,
                              @Payload UpdateMessageRequest request, Principal principal) {
        messageService.updateMessageFromWebSocket(channelId, messageId, request, principal.getName());
    }

    @MessageMapping("/channels/{channelId}/messages/{messageId}/delete")
    public void deleteMessage(@DestinationVariable UUID channelId, @DestinationVariable UUID messageId, Principal principal) {
        messageService.deleteMessageFromWebSocket(channelId, messageId, principal.getName());
    }

    @MessageMapping("/channels/{channelId}/messages/{messageId}/reactions")
    public void addReaction(@DestinationVariable UUID channelId, @DestinationVariable UUID messageId,
                            @Valid @Payload MessageReactionRequest request, Principal principal) {
        messageService.addMessageReactionFromWebSocket(channelId, messageId, request, principal.getName());
    }

    @MessageMapping("/channels/{channelId}/messages/{messageId}/reactions/remove")
    public void removeReaction(@DestinationVariable UUID channelId, @DestinationVariable UUID messageId, Principal principal) {
        messageService.removeMessageReactionFromWebSocket(channelId, messageId, principal.getName());
    }

    @MessageMapping("/channels/{channelId}/messages/{messageId}/pin")
    public void pinMessage(@DestinationVariable UUID channelId, @DestinationVariable UUID messageId, Principal principal) {
        pinnedMessageService.pinMessageFromWebSocket(channelId, messageId, principal.getName());
    }

    @MessageMapping("/channels/{channelId}/messages/{messageId}/pin/remove")
    public void unpinMessage(@DestinationVariable UUID channelId, @DestinationVariable UUID messageId, Principal principal) {
        pinnedMessageService.unpinMessageFromWebSocket(channelId, messageId, principal.getName());
    }

    @MessageMapping("/channels/{channelId}/typing")
    public void typing(@DestinationVariable UUID channelId, @Payload TypingRequest request, Principal principal) {
        UUID userId = userRepository.findByEmail(principal.getName()).orElseThrow().getId();
        String key = channelId + ":" + userId;
        long now = System.currentTimeMillis();
        Long previous = typingUpdates.get(key);
        if (request.typing() && previous != null && now - previous < 1500) return;
        if (request.typing()) typingUpdates.put(key, now);
        else typingUpdates.remove(key);
        ChatMessageEvent event = new ChatMessageEvent(UUID.randomUUID(), request.typing() ? ChatMessageEvent.Type.TYPING_STARTED : ChatMessageEvent.Type.TYPING_STOPPED,
                channelId, null, userId, Instant.now(), null);
        messagingTemplate.convertAndSend("/topic/channels/" + channelId + "/messages", event);
    }

    public record TypingRequest(boolean typing) {
    }
}
