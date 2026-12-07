package com.k955.subnet.dtos.WorkspaceCalendar;

import com.k955.subnet.dtos.User.UserProfileResponse;
import com.k955.subnet.enums.Calendar.Status;
import com.k955.subnet.enums.Calendar.Type;

import java.time.Instant;
import java.util.UUID;

public record EventSubmitResponse(

        UUID id,

        UUID workspaceId,

        String title,

        String description,

        Type type,

        boolean allDay,

        Instant startAt,

        Instant endAt,

        UserProfileResponse assignedTo,

        UserProfileResponse requestedBy,

        Status status,

        UserProfileResponse reviewedBy,

        Instant reviewedAt,

        Instant createdAt,

        Instant updatedAt

) {
}
