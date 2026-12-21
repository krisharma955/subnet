package com.k955.subnet.dtos.Message;

import java.time.Instant;
import java.util.UUID;

public record ChatMessageEvent(
        UUID eventId,
        Type eventType,
        UUID channelId,
        Instant occurredAt,
        MessageResponse message
) {
    public enum Type {
        MESSAGE_CREATED,
        MESSAGE_REPLY_CREATED
    }
}
