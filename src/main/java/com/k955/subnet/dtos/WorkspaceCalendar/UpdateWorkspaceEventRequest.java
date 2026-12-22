package com.k955.subnet.dtos.WorkspaceCalendar;

import com.k955.subnet.enums.Calendar.Status;
import com.k955.subnet.enums.Calendar.Type;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record UpdateWorkspaceEventRequest(
        @Size(max = 150, message = "Event title cannot exceed 150 characters.")
        String title,
        @Size(max = 2000, message = "Event description cannot exceed 2,000 characters.")
        String description,
        Type type,
        Status status,
        Instant startAt,
        Instant endAt,
        Boolean allDay,
        UUID assignedToId
) {
}
