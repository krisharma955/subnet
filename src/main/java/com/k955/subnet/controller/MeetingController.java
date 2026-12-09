package com.k955.subnet.controller;

import com.k955.subnet.dtos.Meeting.*;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import com.k955.subnet.enums.Meeting.MeetingType;
import com.k955.subnet.service.MeetingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/meetings")
@RequiredArgsConstructor
public class MeetingController {

    private final MeetingService meetingService;

    @PostMapping("/instant")
    public ResponseEntity<MeetingResponse> createInstantMeeting(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody CreateInstantMeetingRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(meetingService.createInstantMeeting(workspaceId, request));
    }

    @PostMapping("/schedule")
    public ResponseEntity<MeetingResponse> scheduleMeeting(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody ScheduleMeetingRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(meetingService.scheduleMeeting(workspaceId, request));
    }

    @GetMapping
    public ResponseEntity<Page<MeetingResponse>> listMeetings(
            @PathVariable UUID workspaceId,
            @RequestParam(required = false) MeetingStatus status,
            @RequestParam(required = false) MeetingType meetingType,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(meetingService.listMeetings(workspaceId, status, meetingType, from, to, pageable));
    }

    @GetMapping("/{meetingId}")
    public ResponseEntity<MeetingDetailsResponse> getMeetingDetails(
            @PathVariable UUID workspaceId,
            @PathVariable UUID meetingId
    ) {
        return ResponseEntity.ok(meetingService.getMeetingDetails(workspaceId, meetingId));
    }

    @PatchMapping("/{meetingId}")
    public ResponseEntity<MeetingResponse> updateMeeting(
            @PathVariable UUID workspaceId,
            @PathVariable UUID meetingId,
            @Valid @RequestBody UpdateMeetingRequest request
    ) {
        return ResponseEntity.ok(meetingService.updateMeeting(workspaceId, meetingId, request));
    }

    @PostMapping("/{meetingId}/start")
    public ResponseEntity<MeetingResponse> startScheduledMeeting(
            @PathVariable UUID workspaceId,
            @PathVariable UUID meetingId
    ) {
        return ResponseEntity.ok(meetingService.startScheduledMeeting(workspaceId, meetingId));
    }

    @PostMapping("/{meetingId}/join")
    public ResponseEntity<JoinMeetingResponse> joinMeeting(
            @PathVariable UUID workspaceId,
            @PathVariable UUID meetingId
    ) {
        return ResponseEntity.ok(meetingService.joinMeeting(workspaceId, meetingId));
    }

    @PostMapping("/{meetingId}/leave")
    public ResponseEntity<Void> leaveMeeting(
            @PathVariable UUID workspaceId,
            @PathVariable UUID meetingId
    ) {
        meetingService.leaveMeeting(workspaceId, meetingId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{meetingId}/end")
    public ResponseEntity<MeetingResponse> endMeeting(
            @PathVariable UUID workspaceId,
            @PathVariable UUID meetingId
    ) {
        return ResponseEntity.ok(meetingService.endMeeting(workspaceId, meetingId));
    }

    @PostMapping("/{meetingId}/cancel")
    public ResponseEntity<MeetingResponse> cancelMeeting(
            @PathVariable UUID workspaceId,
            @PathVariable UUID meetingId
    ) {
        return ResponseEntity.ok(meetingService.cancelMeeting(workspaceId, meetingId));
    }

}
