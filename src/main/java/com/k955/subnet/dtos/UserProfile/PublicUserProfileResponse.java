package com.k955.subnet.dtos.UserProfile;

import com.k955.subnet.dtos.User.UserProfileResponse;

public record PublicUserProfileResponse(
        UserProfileResponse user,
        String username,
        String bio,
        String avatarKey,
        String avatarSeed,
        String bannerKey,
        String website,
        String location,
        String customStatus
) {
}
