package com.k955.subnet.dtos.PersonalCalendar;

import com.k955.subnet.enums.Calendar.Status;
import com.k955.subnet.enums.Calendar.Type;

import java.time.Instant;

public record UpdatePersonalEventRequest(
        String title,
        String description,
        Type type,
        Status status,
        Instant startAt,
        Instant endAt,
        Boolean allDay
) {
}
