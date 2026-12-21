package com.k955.subnet.dtos.Channel;

import com.k955.subnet.enums.Channel.Type;
import com.k955.subnet.enums.ChannelJoinRequest.Status;

import java.time.Instant;
import java.util.UUID;

public record ChannelDiscoveryResponse(
        UUID id,
        String name,
        String description,
        Type type,
        UUID workspaceId,
        Instant createdAt,
        Instant updatedAt,
        boolean isMember,
        Status joinRequestStatus,
        UUID joinRequestId,
        boolean canJoin,
        boolean canRequestAccess
) {
}
