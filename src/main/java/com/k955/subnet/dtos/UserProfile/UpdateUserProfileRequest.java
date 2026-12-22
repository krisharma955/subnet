package com.k955.subnet.dtos.UserProfile;

import jakarta.validation.constraints.Size;

public record UpdateUserProfileRequest(
        @Size(min = 3, max = 30, message = "Username must be between 3 and 30 characters.")
        String username,
        @Size(max = 500, message = "Bio cannot exceed 500 characters.")
        String bio,
        @Size(max = 2048, message = "Website URL cannot exceed 2,048 characters.")
        String website,
        @Size(max = 100, message = "Location cannot exceed 100 characters.")
        String location,
        @Size(max = 80, message = "Custom status cannot exceed 80 characters.")
        String customStatus
) {
}
