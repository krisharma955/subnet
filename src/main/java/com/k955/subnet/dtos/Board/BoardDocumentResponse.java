package com.k955.subnet.dtos.Board;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

public record BoardDocumentResponse(
        UUID boardId,
        JsonNode elements,
        JsonNode appState,
        Long revision,
        UUID updatedBy,
        Instant updatedAt
) {
}
