package com.k955.subnet.dtos.UserProfile;

public record UpdateUserProfileRequest(
        String username,
        String bio,
        String website,
        String location,
        String customStatus
) {
}
