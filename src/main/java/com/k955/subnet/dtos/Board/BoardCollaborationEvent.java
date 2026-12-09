package com.k955.subnet.dtos.Board;

import com.fasterxml.jackson.databind.JsonNode;
import com.k955.subnet.enums.Board.BoardEventType;

import java.time.Instant;
import java.util.UUID;

public record BoardCollaborationEvent(
        UUID eventId,
        UUID boardId,
        BoardEventType eventType,
        UUID userId,
        String clientId,
        Long baseRevision,
        JsonNode payload,
        Instant createdAt
) {
}
