package com.k955.subnet.dtos.Meeting;

import com.k955.subnet.enums.Meeting.MeetingParticipantRole;

import java.time.Instant;
import java.util.UUID;

public record JoinMeetingResponse(
        UUID meetingId,
        String roomName,
        String livekitUrl,
        String accessToken,
        Instant tokenExpiresAt,
        MeetingParticipantRole role
) {
}
