package com.k955.subnet.dtos.PinnedMessage;

import com.k955.subnet.dtos.Message.MessageResponse;
import com.k955.subnet.dtos.User.UserProfileResponse;

import java.time.Instant;
import java.util.UUID;

public record PinnedMessageResponse(
    UUID id,
    UUID channelId,
    MessageResponse message,
    UserProfileResponse pinnedBy,
    Instant pinnedAt
) {
}
