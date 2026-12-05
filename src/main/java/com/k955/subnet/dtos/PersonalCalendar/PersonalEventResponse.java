package com.k955.subnet.dtos.PersonalCalendar;

import com.k955.subnet.dtos.User.UserProfileResponse;
import com.k955.subnet.enums.Calendar.Scope;
import com.k955.subnet.enums.Calendar.Status;
import com.k955.subnet.enums.Calendar.Type;

import java.time.Instant;
import java.util.UUID;

public record PersonalEventResponse(
        UUID id,
        String title,
        String description,
        Scope scope,
        Type type,
        Status status,
        UserProfileResponse createdBy,
        Instant startAt,
        Instant endAt,
        Boolean allDay,
        Instant createdAt,
        Instant updatedAt
) {
}
