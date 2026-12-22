package com.k955.subnet.service.impl;

import com.k955.subnet.dtos.Message.ChatMessageEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class ChatEventPublisher {

    private final ApplicationEventPublisher eventPublisher;

    public ChatEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void publish(ChatMessageEvent.Type type, UUID channelId, UUID messageId, UUID actorId, Object payload) {
        eventPublisher.publishEvent(new ChatMessageEvent(
                UUID.randomUUID(), type, channelId, messageId, actorId, Instant.now(), payload
        ));
    }
}
