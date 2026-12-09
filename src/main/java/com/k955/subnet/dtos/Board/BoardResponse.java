package com.k955.subnet.dtos.Board;

import java.time.Instant;
import java.util.UUID;

public record BoardResponse(
        UUID id,
        UUID workspaceId,
        UUID createdById,
        String createdByName,
        String name,
        String description,
        Long latestRevision,
        Instant createdAt,
        Instant updatedAt
) {
}
