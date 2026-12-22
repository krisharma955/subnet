package com.k955.subnet.service.impl;

import tools.jackson.databind.node.JsonNodeFactory;
import com.k955.subnet.Util.RolePolicy;
import com.k955.subnet.dtos.Board.BoardResponse;
import com.k955.subnet.dtos.Meeting.*;
import com.k955.subnet.entity.*;
import com.k955.subnet.enums.Calendar.Scope;
import com.k955.subnet.enums.Calendar.Status;
import com.k955.subnet.enums.Calendar.Type;
import com.k955.subnet.enums.Meeting.MeetingParticipantRole;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import com.k955.subnet.enums.Meeting.MeetingType;
import com.k955.subnet.exception.*;
import com.k955.subnet.mapper.BoardMapper;
import com.k955.subnet.mapper.MeetingMapper;
import com.k955.subnet.repository.*;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.LiveKitService;
import com.k955.subnet.service.MeetingService;
import com.k955.subnet.service.MeetingReminderService;
import com.k955.subnet.specification.MeetingSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MeetingServiceImpl implements MeetingService {

    private final MeetingRepository meetingRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceBoardRepository workspaceBoardRepository;
    private final BoardDocumentRepository boardDocumentRepository;
    private final MeetingBoardRepository meetingBoardRepository;
    private final CalendarEventRepository calendarEventRepository;
    private final LiveKitService liveKitService;
    private final JwtAuthUtil jwtAuthUtil;
    private final RolePolicy rolePolicy;
    private final MeetingMapper meetingMapper;
    private final BoardMapper boardMapper;
    private final TransactionTemplate transactionTemplate;
    private final MeetingReminderService meetingReminderService;

    @Override
    public MeetingResponse createInstantMeeting(UUID workspaceId, CreateInstantMeetingRequest request) {
        User currentUser = jwtAuthUtil.getCurrentUser();
        WorkspaceMember membership = requireActiveMembership(workspaceId, currentUser.getId());
        requireMeetingManagementPermission(membership);

        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_NOT_FOUND, "Workspace not found."
                ));

        String roomName = generateRoomName(workspaceId);
        liveKitService.createRoom(roomName);

        try {
            Meeting saved = transactionTemplate.execute(status -> {
                Instant now = Instant.now();
                Meeting meeting = Meeting.builder()
                        .workspace(workspace)
                        .host(currentUser)
                        .title(request.title().trim())
                        .description(request.description())
                        .roomName(roomName)
                        .status(MeetingStatus.LIVE)
                        .meetingType(MeetingType.INSTANT)
                        .startedAt(now)
                        .boardEnabled(true)
                        .screenSharingEnabled(true)
                        .build();
                Meeting persistedMeeting = meetingRepository.save(meeting);
                createAndAttachDefaultBoard(workspace, currentUser, persistedMeeting);
                return persistedMeeting;
            });
            return meetingMapper.toMeetingResponse(saved);
        } catch (RuntimeException ex) {
            log.error("Failed to persist instant meeting after provisioning LiveKit room={}. Attempting cleanup.", roomName, ex);
            try {
                liveKitService.endRoom(roomName);
            } catch (RuntimeException cleanupEx) {
                log.error("CRITICAL: Failed to clean up LiveKit room={} after DB failure. Manual cleanup may be required.",
                        roomName, cleanupEx);
            }
            throw ex;
        }
    }

    @Override
    @Transactional
    public MeetingResponse scheduleMeeting(UUID workspaceId, ScheduleMeetingRequest request) {
        User currentUser = jwtAuthUtil.getCurrentUser();
        WorkspaceMember membership = requireActiveMembership(workspaceId, currentUser.getId());
        requireMeetingManagementPermission(membership);

        if (!request.scheduledAt().isAfter(Instant.now())) {
            throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "Choose a meeting start time in the future.");
        }

        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_NOT_FOUND, "Workspace not found."
                ));

        Instant endAt = request.scheduledAt().plus(request.durationMinutes(), ChronoUnit.MINUTES);

        CalendarEvent calendarEvent = CalendarEvent.builder()
                .title(request.title().trim())
                .description(request.description())
                .scope(Scope.WORKSPACE)
                .type(Type.MEETING)
                .status(Status.SCHEDULED)
                .createdBy(currentUser)
                .workspace(workspace)
                .startAt(request.scheduledAt())
                .endAt(endAt)
                .allDay(false)
                .build();
        CalendarEvent savedEvent = calendarEventRepository.save(calendarEvent);

        Meeting meeting = Meeting.builder()
                .workspace(workspace)
                .calendarEvent(savedEvent)
                .host(currentUser)
                .title(request.title().trim())
                .description(request.description())
                .roomName(generateRoomName(workspaceId))
                .status(MeetingStatus.SCHEDULED)
                .meetingType(MeetingType.SCHEDULED)
                .scheduledAt(request.scheduledAt())
                .boardEnabled(true)
                .screenSharingEnabled(true)
                .build();
        Meeting savedMeeting = meetingRepository.save(meeting);
        createAndAttachDefaultBoard(workspace, currentUser, savedMeeting);
        meetingReminderService.scheduleForMeeting(savedMeeting);

        return meetingMapper.toMeetingResponse(savedMeeting);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MeetingResponse> listMeetings(
            UUID workspaceId,
            MeetingStatus status,
            MeetingType meetingType,
            Instant from,
            Instant to,
            Pageable pageable
    ) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        requireActiveMembership(workspaceId, userId);

        return meetingRepository
                .findAll(MeetingSpecification.filterBy(workspaceId, status, meetingType, from, to), pageable)
                .map(meetingMapper::toMeetingResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public MeetingDetailsResponse getMeetingDetails(UUID workspaceId, UUID meetingId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        requireActiveMembership(workspaceId, userId);

        Meeting meeting = meetingRepository.findByIdAndWorkspaceIdWithDetails(meetingId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MEETING_NOT_FOUND, "Meeting not found."
                ));

        List<MeetingParticipantResponse> participants = meetingParticipantRepository
                .findAllByMeetingIdWithUser(meetingId)
                .stream()
                .map(meetingMapper::toParticipantResponse)
                .toList();

        List<BoardResponse> boards = meetingBoardRepository.findAllByMeetingIdWithBoard(meetingId)
                .stream()
                .map(mb -> {
                    Long revision = boardDocumentRepository.findByBoardId(mb.getBoard().getId())
                            .map(BoardDocument::getRevision)
                            .orElse(0L);
                    return boardMapper.toBoardResponse(mb.getBoard(), revision);
                })
                .toList();

        return new MeetingDetailsResponse(
                meeting.getId(),
                meeting.getWorkspace().getId(),
                meeting.getCalendarEvent() != null ? meeting.getCalendarEvent().getId() : null,
                meeting.getTitle(),
                meeting.getDescription(),
                meeting.getHost().getId(),
                meetingMapper.toUserProfileResponse(meeting.getHost()),
                meeting.getRoomName(),
                meeting.getMeetingType(),
                meeting.getStatus(),
                meeting.getScheduledAt(),
                meeting.getStartedAt(),
                meeting.getEndedAt(),
                meeting.getBoardEnabled(),
                meeting.getScreenSharingEnabled(),
                participants.size(),
                participants,
                boards,
                meeting.getStatus() == MeetingStatus.LIVE,
                meeting.getCreatedAt(),
                meeting.getUpdatedAt()
        );
    }

    @Override
    @Transactional
    public MeetingResponse updateMeeting(UUID workspaceId, UUID meetingId, UpdateMeetingRequest request) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        WorkspaceMember membership = requireActiveMembership(workspaceId, userId);
        requireMeetingManagementPermission(membership);

        Meeting meeting = meetingRepository.findByIdAndWorkspaceIdWithDetails(meetingId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MEETING_NOT_FOUND, "Meeting not found."
                ));

        if (meeting.getStatus() != MeetingStatus.SCHEDULED) {
            throw new ConflictException(
                    ErrorCode.MEETING_NOT_SCHEDULED,
                    "Only scheduled meetings can be updated."
            );
        }

        if (request.title() != null) {
            meeting.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            meeting.setDescription(request.description());
        }
        if (request.scheduledAt() != null) {
            if (!request.scheduledAt().isAfter(Instant.now())) {
                throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "Choose a meeting start time in the future.");
            }
            meeting.setScheduledAt(request.scheduledAt());
        }

        CalendarEvent event = meeting.getCalendarEvent();
        if (event != null) {
            if (request.title() != null) {
                event.setTitle(request.title().trim());
            }
            if (request.description() != null) {
                event.setDescription(request.description());
            }
            if (request.scheduledAt() != null || request.durationMinutes() != null) {
                Instant startAt = request.scheduledAt() != null ? request.scheduledAt() : event.getStartAt();
                long durationMinutes = request.durationMinutes() != null
                        ? request.durationMinutes()
                        : Math.max(5, ChronoUnit.MINUTES.between(event.getStartAt(), event.getEndAt()));
                event.setStartAt(startAt);
                event.setEndAt(startAt.plus(durationMinutes, ChronoUnit.MINUTES));
            }
            calendarEventRepository.save(event);
        }

        Meeting saved = meetingRepository.save(meeting);
        if (request.scheduledAt() != null) {
            meetingReminderService.scheduleForMeeting(saved);
        }
        return meetingMapper.toMeetingResponse(saved);
    }

    @Override
    public MeetingResponse startScheduledMeeting(UUID workspaceId, UUID meetingId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        WorkspaceMember membership = requireActiveMembership(workspaceId, userId);
        requireMeetingManagementPermission(membership);

        Meeting existing = meetingRepository.findByIdAndWorkspaceId(meetingId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MEETING_NOT_FOUND, "Meeting not found."
                ));

        if (existing.getStatus() == MeetingStatus.LIVE) {
            throw new ConflictException(ErrorCode.MEETING_ALREADY_STARTED, "Meeting is already live.");
        }
        if (existing.getStatus() == MeetingStatus.CANCELLED) {
            throw new ConflictException(ErrorCode.MEETING_ALREADY_CANCELLED, "Cancelled meeting cannot be started.");
        }
        if (existing.getStatus() != MeetingStatus.SCHEDULED) {
            throw new ConflictException(ErrorCode.MEETING_NOT_SCHEDULED, "Only scheduled meetings can be started.");
        }

        Instant now = Instant.now();
        Integer updated = transactionTemplate.execute(status ->
                meetingRepository.updateStatusAtomically(
                        meetingId,
                        workspaceId,
                        MeetingStatus.SCHEDULED,
                        MeetingStatus.LIVE,
                        now,
                        now
                )
        );

        if (updated == null || updated == 0) {
            throw new ConflictException(ErrorCode.MEETING_ALREADY_STARTED, "Meeting could not be started because its state changed.");
        }

        try {
            liveKitService.createRoom(existing.getRoomName());
        } catch (RuntimeException ex) {
            log.error("LiveKit room creation failed for meetingId={}, roomName={}. Reverting meeting status to SCHEDULED.",
                    meetingId, existing.getRoomName(), ex);
            transactionTemplate.executeWithoutResult(status ->
                    meetingRepository.updateStatusAtomically(
                            meetingId,
                            workspaceId,
                            MeetingStatus.LIVE,
                            MeetingStatus.SCHEDULED,
                            null,
                            Instant.now()
                    )
            );
            throw ex;
        }

        Meeting liveMeeting = meetingRepository.findByIdAndWorkspaceId(meetingId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.MEETING_NOT_FOUND, "Meeting not found."));
        meetingReminderService.cancelForMeeting(meetingId);
        return meetingMapper.toMeetingResponse(liveMeeting);
    }

    @Override
    @Transactional
    public JoinMeetingResponse joinMeeting(UUID workspaceId, UUID meetingId) {
        User currentUser = jwtAuthUtil.getCurrentUser();
        requireActiveMembership(workspaceId, currentUser.getId());

        Meeting meeting = meetingRepository.findByIdAndWorkspaceId(meetingId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MEETING_NOT_FOUND, "Meeting not found."
                ));

        if (meeting.getStatus() == MeetingStatus.ENDED) {
            throw new ConflictException(ErrorCode.MEETING_ALREADY_ENDED, "Meeting has already ended.");
        }
        if (meeting.getStatus() == MeetingStatus.CANCELLED) {
            throw new ConflictException(ErrorCode.MEETING_ALREADY_CANCELLED, "Meeting has been cancelled.");
        }
        if (meeting.getStatus() != MeetingStatus.LIVE) {
            throw new ConflictException(ErrorCode.MEETING_NOT_JOINABLE, "Meeting is not live yet.");
        }

        MeetingParticipantRole participantRole = meeting.getHost().getId().equals(currentUser.getId())
                ? MeetingParticipantRole.HOST
                : MeetingParticipantRole.PARTICIPANT;

        String token = liveKitService.generateAccessToken(
                meeting.getRoomName(),
                currentUser.getId(),
                currentUser.getName(),
                true
        );
        Instant expiresAt = Instant.now().plusSeconds(liveKitService.getTokenTtlSeconds());

        Instant now = Instant.now();
        MeetingParticipant participant = meetingParticipantRepository
                .findByMeetingIdAndUserId(meetingId, currentUser.getId())
                .orElseGet(() -> MeetingParticipant.builder()
                        .meeting(meeting)
                        .user(currentUser)
                        .role(participantRole)
                        .firstJoinedAt(now)
                        .build());
        if (participant.getFirstJoinedAt() == null) {
            participant.setFirstJoinedAt(now);
        }
        participant.setLastJoinedAt(now);
        meetingParticipantRepository.save(participant);

        return new JoinMeetingResponse(
                meeting.getId(),
                meeting.getRoomName(),
                liveKitService.getLivekitUrl(),
                token,
                expiresAt,
                participantRole
        );
    }

    @Override
    @Transactional
    public void leaveMeeting(UUID workspaceId, UUID meetingId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        requireActiveMembership(workspaceId, userId);

        meetingRepository.findByIdAndWorkspaceId(meetingId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MEETING_NOT_FOUND, "Meeting not found."
                ));

        meetingParticipantRepository.findByMeetingIdAndUserId(meetingId, userId)
                .ifPresent(participant -> {
                    participant.setLastLeftAt(Instant.now());
                    meetingParticipantRepository.save(participant);
                });
    }

    @Override
    @Transactional
    public MeetingResponse endMeeting(UUID workspaceId, UUID meetingId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        WorkspaceMember membership = requireActiveMembership(workspaceId, userId);
        requireMeetingManagementPermission(membership);

        Meeting meeting = meetingRepository.findByIdAndWorkspaceId(meetingId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MEETING_NOT_FOUND, "Meeting not found."
                ));

        if (meeting.getStatus() == MeetingStatus.ENDED) {
            return meetingMapper.toMeetingResponse(meeting);
        }
        if (meeting.getStatus() != MeetingStatus.LIVE) {
            throw new ConflictException(ErrorCode.MEETING_NOT_LIVE, "Only live meetings can be ended.");
        }

        Instant now = Instant.now();
        meetingRepository.endMeetingIfLive(meetingId, now, now);

        try {
            liveKitService.endRoom(meeting.getRoomName());
        } catch (RuntimeException ex) {
            log.warn("Failed to terminate LiveKit room={} during endMeeting (may already be closed)", meeting.getRoomName(), ex);
        }

        List<MeetingParticipant> participants = meetingParticipantRepository.findAllByMeetingId(meetingId);
        for (MeetingParticipant participant : participants) {
            if (participant.getLastJoinedAt() != null &&
                    (participant.getLastLeftAt() == null || participant.getLastLeftAt().isBefore(participant.getLastJoinedAt()))) {
                participant.setLastLeftAt(now);
            }
        }
        meetingParticipantRepository.saveAll(participants);

        Meeting endedMeeting = meetingRepository.findByIdAndWorkspaceId(meetingId, workspaceId)
                .orElse(meeting);
        return meetingMapper.toMeetingResponse(endedMeeting);
    }

    @Override
    @Transactional
    public MeetingResponse cancelMeeting(UUID workspaceId, UUID meetingId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        WorkspaceMember membership = requireActiveMembership(workspaceId, userId);
        requireMeetingManagementPermission(membership);

        Meeting meeting = meetingRepository.findByIdAndWorkspaceIdWithDetails(meetingId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MEETING_NOT_FOUND, "Meeting not found."
                ));

        if (meeting.getStatus() == MeetingStatus.CANCELLED) {
            throw new ConflictException(ErrorCode.MEETING_ALREADY_CANCELLED, "Meeting is already cancelled.");
        }
        if (meeting.getStatus() != MeetingStatus.SCHEDULED) {
            throw new ConflictException(ErrorCode.MEETING_NOT_SCHEDULED, "Only scheduled meetings can be cancelled.");
        }

        meeting.setStatus(MeetingStatus.CANCELLED);
        CalendarEvent event = meeting.getCalendarEvent();
        if (event != null) {
            event.setStatus(Status.CANCELLED);
            calendarEventRepository.save(event);
        }

        Meeting saved = meetingRepository.save(meeting);
        meetingReminderService.cancelForMeeting(meetingId);
        return meetingMapper.toMeetingResponse(saved);
    }

    private WorkspaceMember requireActiveMembership(UUID workspaceId, UUID userId) {
        return workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ForbiddenException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND,
                        "Active workspace membership is required."
                ));
    }

    private void requireMeetingManagementPermission(WorkspaceMember membership) {
        if (!rolePolicy.canManageMeetings(membership.getRole())) {
            throw new ForbiddenException(
                    ErrorCode.MEETING_ACCESS_DENIED,
                    "Only workspace owners and admins can manage meetings."
            );
        }
    }

    private String generateRoomName(UUID workspaceId) {
        return "subnet-" + workspaceId.toString().substring(0, 8) + "-" + UUID.randomUUID();
    }

    private void createAndAttachDefaultBoard(Workspace workspace, User creator, Meeting meeting) {
        WorkspaceBoard board = WorkspaceBoard.builder()
                .workspace(workspace)
                .createdBy(creator)
                .name("Board: " + meeting.getTitle())
                .description("Collaborative whiteboard for meeting " + meeting.getTitle())
                .build();
        WorkspaceBoard savedBoard = workspaceBoardRepository.save(board);

        BoardDocument document = BoardDocument.builder()
                .board(savedBoard)
                .elements(JsonNodeFactory.instance.arrayNode())
                .appState(JsonNodeFactory.instance.objectNode())
                .revision(0L)
                .updatedBy(creator)
                .build();
        boardDocumentRepository.save(document);

        MeetingBoard meetingBoard = MeetingBoard.builder()
                .id(new MeetingBoardId(meeting.getId(), savedBoard.getId()))
                .meeting(meeting)
                .board(savedBoard)
                .attachedBy(creator)
                .build();
        meetingBoardRepository.save(meetingBoard);
    }
}
