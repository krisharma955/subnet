package com.k955.subnet.dtos.Meeting;

import com.k955.subnet.enums.Meeting.MeetingStatus;
import com.k955.subnet.enums.Meeting.MeetingType;

import java.time.Instant;
import java.util.UUID;

public record MeetingResponse(
        UUID id,
        UUID workspaceId,
        UUID calendarEventId,
        String title,
        String description,
        UUID hostId,
        String roomName,
        MeetingType meetingType,
        MeetingStatus status,
        Instant scheduledAt,
        Instant startedAt,
        Instant endedAt,
        Boolean boardEnabled,
        Boolean screenSharingEnabled,
        Instant createdAt,
        Instant updatedAt
) {
}
