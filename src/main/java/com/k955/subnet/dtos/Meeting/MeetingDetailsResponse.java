package com.k955.subnet.dtos.Meeting;

import com.k955.subnet.dtos.Board.BoardResponse;
import com.k955.subnet.dtos.User.UserProfileResponse;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import com.k955.subnet.enums.Meeting.MeetingType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MeetingDetailsResponse(
        UUID id,
        UUID workspaceId,
        UUID calendarEventId,
        String title,
        String description,
        UUID hostId,
        UserProfileResponse host,
        String roomName,
        MeetingType meetingType,
        MeetingStatus status,
        Instant scheduledAt,
        Instant startedAt,
        Instant endedAt,
        Boolean boardEnabled,
        Boolean screenSharingEnabled,
        long participantCount,
        List<MeetingParticipantResponse> participants,
        List<BoardResponse> boards,
        boolean joinable,
        Instant createdAt,
        Instant updatedAt
) {
}
