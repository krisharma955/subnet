package com.k955.subnet.dtos.WorkspaceCalendar;

import com.k955.subnet.enums.Calendar.Status;
import com.k955.subnet.enums.Calendar.Type;

import java.time.Instant;
import java.util.UUID;

public record UpdateWorkspaceEventRequest(
        String title,
        String description,
        Type type,
        Status status,
        Instant startAt,
        Instant endAt,
        Boolean allDay,
        UUID assignedToId
) {
}
