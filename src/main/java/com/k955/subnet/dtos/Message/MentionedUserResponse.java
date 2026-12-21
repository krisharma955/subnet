package com.k955.subnet.dtos.Message;

import java.util.UUID;

public record MentionedUserResponse(
        UUID userId,
        String username,
        String displayName,
        String avatarKey,
        String avatarSeed
) {
}
