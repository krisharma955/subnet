package com.k955.subnet.dtos.UserProfile;

import com.k955.subnet.dtos.User.UserProfileResponse;
import com.k955.subnet.enums.UserProfile.AvatarType;

import java.time.Instant;
import java.util.UUID;

public record DetailedUserProfileResponse(
        UUID id,
        UserProfileResponse user,
        String username,
        String bio,
        AvatarType avatarType,
        String avatarKey,
        String avatarSeed,
        String bannerKey,
        String website,
        String location,
        String customStatus,
        Instant createdAt,
        Instant updatedAt
) {
}
