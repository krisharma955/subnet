package com.k955.subnet.dtos.Board;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

public record BoardVersionResponse(
        UUID id,
        UUID boardId,
        Long revision,
        JsonNode documentSnapshot,
        UUID createdBy,
        Instant createdAt
) {
}
