package com.k955.subnet.dtos.Meeting;

import com.k955.subnet.enums.Meeting.MeetingParticipantRole;

import java.time.Instant;
import java.util.UUID;

public record MeetingParticipantResponse(
        UUID id,
        UUID userId,
        String name,
        String email,
        MeetingParticipantRole role,
        Instant firstJoinedAt,
        Instant lastJoinedAt,
        Instant lastLeftAt
) {
}
