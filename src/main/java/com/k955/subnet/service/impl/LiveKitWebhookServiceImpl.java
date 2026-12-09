package com.k955.subnet.service.impl;

import com.k955.subnet.entity.Meeting;
import com.k955.subnet.entity.MeetingParticipant;
import com.k955.subnet.entity.User;
import com.k955.subnet.enums.Meeting.MeetingParticipantRole;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import com.k955.subnet.repository.MeetingParticipantRepository;
import com.k955.subnet.repository.MeetingRepository;
import com.k955.subnet.repository.UserRepository;
import com.k955.subnet.service.LiveKitService;
import com.k955.subnet.service.LiveKitWebhookService;
import livekit.LivekitWebhook;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LiveKitWebhookServiceImpl implements LiveKitWebhookService {

    private final LiveKitService liveKitService;
    private final MeetingRepository meetingRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public void processWebhook(String rawBody, String authorizationHeader) {
        LivekitWebhook.WebhookEvent event = liveKitService.verifyAndParseWebhook(rawBody, authorizationHeader);
        String eventType = event.getEvent();
        String roomName = event.hasRoom() ? event.getRoom().getName() : null;
        Instant eventTime = event.getCreatedAt() > 0
                ? Instant.ofEpochSecond(event.getCreatedAt())
                : Instant.now();

        if (roomName == null || roomName.isBlank()) {
            log.debug("Ignoring LiveKit webhook event={} without room name", eventType);
            return;
        }

        Optional<Meeting> meetingOpt = meetingRepository.findByRoomName(roomName);
        if (meetingOpt.isEmpty()) {
            log.debug("Ignoring LiveKit webhook event={} for unknown room={}", eventType, roomName);
            return;
        }
        Meeting meeting = meetingOpt.get();

        switch (eventType) {
            case "room_started" -> handleRoomStarted(meeting, eventTime);
            case "room_finished" -> handleRoomFinished(meeting, eventTime);
            case "participant_joined" -> handleParticipantJoined(meeting, event, eventTime);
            case "participant_left", "participant_connection_aborted" -> handleParticipantLeft(meeting, event, eventTime);
            default -> log.debug("Unhandled LiveKit webhook event={}", eventType);
        }
    }

    private void handleRoomStarted(Meeting meeting, Instant eventTime) {
        if (meeting.getStatus() == MeetingStatus.SCHEDULED) {
            meeting.setStatus(MeetingStatus.LIVE);
            if (meeting.getStartedAt() == null) {
                meeting.setStartedAt(eventTime);
            }
            meetingRepository.save(meeting);
        }
    }

    private void handleRoomFinished(Meeting meeting, Instant eventTime) {
        if (meeting.getStatus() != MeetingStatus.LIVE) {
            return;
        }
        if (meeting.getStartedAt() != null && eventTime.isBefore(meeting.getStartedAt())) {
            log.warn("Ignoring stale room_finished webhook for meetingId={} (eventTime={} < startedAt={})",
                    meeting.getId(), eventTime, meeting.getStartedAt());
            return;
        }

        meeting.setStatus(MeetingStatus.ENDED);
        meeting.setEndedAt(eventTime);
        meetingRepository.save(meeting);

        List<MeetingParticipant> participants = meetingParticipantRepository.findAllByMeetingId(meeting.getId());
        for (MeetingParticipant participant : participants) {
            if (participant.getLastJoinedAt() != null &&
                    (participant.getLastLeftAt() == null || participant.getLastLeftAt().isBefore(participant.getLastJoinedAt()))) {
                participant.setLastLeftAt(eventTime);
            }
        }
        meetingParticipantRepository.saveAll(participants);
    }

    private void handleParticipantJoined(Meeting meeting, LivekitWebhook.WebhookEvent event, Instant eventTime) {
        if (!event.hasParticipant()) {
            return;
        }
        UUID userId = parseUserId(event.getParticipant().getIdentity());
        if (userId == null) {
            return;
        }

        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            log.warn("LiveKit participant_joined for unknown userId={}", userId);
            return;
        }

        MeetingParticipant participant = meetingParticipantRepository
                .findByMeetingIdAndUserId(meeting.getId(), userId)
                .orElseGet(() -> {
                    MeetingParticipantRole role = meeting.getHost().getId().equals(userId)
                            ? MeetingParticipantRole.HOST
                            : MeetingParticipantRole.PARTICIPANT;
                    return MeetingParticipant.builder()
                            .meeting(meeting)
                            .user(userOpt.get())
                            .role(role)
                            .firstJoinedAt(eventTime)
                            .build();
                });

        if (participant.getFirstJoinedAt() == null || eventTime.isBefore(participant.getFirstJoinedAt())) {
            participant.setFirstJoinedAt(eventTime);
        }
        if (participant.getLastJoinedAt() == null || eventTime.isAfter(participant.getLastJoinedAt())) {
            participant.setLastJoinedAt(eventTime);
        }
        meetingParticipantRepository.save(participant);
    }

    private void handleParticipantLeft(Meeting meeting, LivekitWebhook.WebhookEvent event, Instant eventTime) {
        if (!event.hasParticipant()) {
            return;
        }
        UUID userId = parseUserId(event.getParticipant().getIdentity());
        if (userId == null) {
            return;
        }

        meetingParticipantRepository.findByMeetingIdAndUserId(meeting.getId(), userId)
                .ifPresent(participant -> {
                    if (participant.getLastLeftAt() == null || eventTime.isAfter(participant.getLastLeftAt())) {
                        participant.setLastLeftAt(eventTime);
                        meetingParticipantRepository.save(participant);
                    }
                });
    }

    private UUID parseUserId(String identity) {
        if (identity == null || identity.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(identity);
        } catch (IllegalArgumentException ex) {
            log.warn("Invalid LiveKit participant identity (expected UUID): {}", identity);
            return null;
        }
    }
}
