package com.k955.subnet.dtos.Message;

import java.time.Instant;
import java.util.UUID;

public record ChatMessageEvent(
        UUID eventId,
        Type eventType,
        UUID channelId,
        UUID messageId,
        UUID actorId,
        Instant occurredAt,
        Object payload
) {
    public enum Type {
        MESSAGE_CREATED,
        MESSAGE_REPLY_CREATED,
        MESSAGE_UPDATED,
        MESSAGE_DELETED,
        REACTION_ADDED,
        REACTION_UPDATED,
        REACTION_REMOVED,
        MESSAGE_PINNED,
        MESSAGE_UNPINNED,
        ATTACHMENT_ADDED,
        ATTACHMENT_REMOVED,
        TYPING_STARTED,
        TYPING_STOPPED,
        PRESENCE_JOINED,
        PRESENCE_LEFT
    }
}
