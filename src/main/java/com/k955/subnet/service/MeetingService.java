package com.k955.subnet.service;

import com.k955.subnet.dtos.Meeting.*;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import com.k955.subnet.enums.Meeting.MeetingType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.UUID;

public interface MeetingService {

    MeetingResponse createInstantMeeting(UUID workspaceId, CreateInstantMeetingRequest request);

    MeetingResponse scheduleMeeting(UUID workspaceId, ScheduleMeetingRequest request);

    Page<MeetingResponse> listMeetings(
            UUID workspaceId,
            MeetingStatus status,
            MeetingType meetingType,
            Instant from,
            Instant to,
            Pageable pageable
    );

    MeetingDetailsResponse getMeetingDetails(UUID workspaceId, UUID meetingId);

    MeetingResponse updateMeeting(UUID workspaceId, UUID meetingId, UpdateMeetingRequest request);

    MeetingResponse startScheduledMeeting(UUID workspaceId, UUID meetingId);

    JoinMeetingResponse joinMeeting(UUID workspaceId, UUID meetingId);

    void leaveMeeting(UUID workspaceId, UUID meetingId);

    MeetingResponse endMeeting(UUID workspaceId, UUID meetingId);

    MeetingResponse cancelMeeting(UUID workspaceId, UUID meetingId);
}
