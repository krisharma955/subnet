package com.k955.subnet.dtos.ChannelJoinRequest;

import com.k955.subnet.enums.ChannelJoinRequest.Status;

import java.time.Instant;
import java.util.UUID;

public record ChannelJoinRequestReviewResponse(
        UUID id,
        UUID channelId,
        String channelName,
        UUID requesterUserId,
        String requesterName,
        String requesterUsername,
        String requesterAvatarKey,
        String requesterAvatarSeed,
        Status status,
        Instant requestedAt,
        UUID reviewedById,
        Instant reviewedAt
) {
}
