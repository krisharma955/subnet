package com.k955.subnet.dtos.Meeting;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record ScheduleMeetingRequest(
        @NotBlank
        @Size(min = 3, max = 150)
        String title,

        @Size(max = 2000)
        String description,

        @NotNull
        @Future
        Instant scheduledAt,

        @NotNull
        @Min(5)
        @Max(480)
        Integer durationMinutes
) {
}
