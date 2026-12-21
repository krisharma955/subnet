package com.k955.subnet.controller;

import com.k955.subnet.dtos.Message.ChatMessageEvent;
import com.k955.subnet.dtos.Message.MessageRequest;
import com.k955.subnet.dtos.Message.MessageResponse;
import com.k955.subnet.service.MessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.Instant;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {

    private final MessageService messageService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/channels/{channelId}/messages")
    public void sendMessage(
            @DestinationVariable UUID channelId,
            @Valid @Payload MessageRequest request,
            Principal principal
    ) {
        MessageResponse saved = messageService.sendMessageFromWebSocket(channelId, request, principal.getName());
        broadcast(channelId, ChatMessageEvent.Type.MESSAGE_CREATED, saved);
    }

    @MessageMapping("/channels/{channelId}/messages/{messageId}/replies")
    public void replyToMessage(
            @DestinationVariable UUID channelId,
            @DestinationVariable UUID messageId,
            @Valid @Payload MessageRequest request,
            Principal principal
    ) {
        MessageResponse saved = messageService.replyToMessageFromWebSocket(
                channelId, messageId, request, principal.getName()
        );
        broadcast(channelId, ChatMessageEvent.Type.MESSAGE_REPLY_CREATED, saved);
    }

    private void broadcast(UUID channelId, ChatMessageEvent.Type type, MessageResponse message) {
        ChatMessageEvent event = new ChatMessageEvent(UUID.randomUUID(), type, channelId, Instant.now(), message);
        messagingTemplate.convertAndSend("/topic/channels/" + channelId + "/messages", event);
    }
}
