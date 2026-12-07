package com.k955.subnet.dtos.WorkspaceCalendar;

import com.k955.subnet.enums.Calendar.Type;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record WorkspaceEventRequest(
        @NotBlank String title,
        @NotBlank String description,
        @NotNull Type type,
        @NotNull Instant startAt,
        @NotNull Instant endAt,
        Boolean allDay,
        UUID assignedToId
) {
}
