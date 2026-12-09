package com.k955.subnet.dtos.Meeting;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateInstantMeetingRequest(
        @NotBlank
        @Size(min = 3, max = 150)
        String title,

        @Size(max = 2000)
        String description
) {
}
