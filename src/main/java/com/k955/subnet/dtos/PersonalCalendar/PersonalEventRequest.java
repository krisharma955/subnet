package com.k955.subnet.dtos.PersonalCalendar;

import com.k955.subnet.enums.Calendar.Scope;
import com.k955.subnet.enums.Calendar.Type;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record PersonalEventRequest(
        @NotBlank String title,
        @NotBlank String description,
        @NotNull Type type,
        @NotNull Instant startAt,
        @NotNull Instant endAt,
        Boolean allDay
) {
}
