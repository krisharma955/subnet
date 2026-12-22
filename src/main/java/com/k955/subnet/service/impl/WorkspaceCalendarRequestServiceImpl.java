package com.k955.subnet.service.impl;

import com.k955.subnet.Util.RolePolicy;
import com.k955.subnet.dtos.WorkspaceCalendar.EventSubmitRequest;
import com.k955.subnet.dtos.WorkspaceCalendar.EventSubmitResponse;
import com.k955.subnet.entity.*;
import com.k955.subnet.enums.Calendar.RequestStatus;
import com.k955.subnet.enums.Calendar.Scope;
import com.k955.subnet.enums.Calendar.Status;
import com.k955.subnet.enums.Calendar.Type;
import com.k955.subnet.enums.WorkspaceMember.Role;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ForbiddenException;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.WorkspaceCalendarRequestMapper;
import com.k955.subnet.repository.*;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.WorkspaceCalendarRequestService;
import com.k955.subnet.service.NotificationService;
import com.k955.subnet.enums.Notification.NotificationReferenceType;
import com.k955.subnet.specification.CalendarEventRequestSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkspaceCalendarRequestServiceImpl implements WorkspaceCalendarRequestService {

    private final JwtAuthUtil jwtAuthUtil;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;
    private final CalendarEventRequestRepository calendarEventRequestRepository;
    private final WorkspaceCalendarRequestMapper workspaceCalendarRequestMapper;
    private final RolePolicy rolePolicy;
    private final CalendarEventRepository calendarEventRepository;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public EventSubmitResponse submitEventRequest(UUID workspaceId, EventSubmitRequest eventSubmitRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        WorkspaceMember workspaceMember = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new BadRequestException(ErrorCode.BAD_REQUEST, "Your Membership related to this Workspace was not found."));

        if (eventSubmitRequest.type() == Type.MEETING && !rolePolicy.canManageMeetings(workspaceMember.getRole())) {
            throw new ForbiddenException(
                    ErrorCode.MEETING_ACCESS_DENIED,
                    "Only workspace owners and admins can create meeting events."
            );
        }

        if (eventSubmitRequest.type() != Type.TASK && eventSubmitRequest.assignedToId() != null) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "Only tasks can have an assignee"
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "Your User Details can't be loaded at the moment. Try Again!"
                ));

        validateEventTime(eventSubmitRequest.startAt(), eventSubmitRequest.endAt());

        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_NOT_FOUND, "Your Workspace Details can't be loaded at the moment. Try Again!"
                ));

        User assignee = getWorkspaceAssignee(workspaceId, eventSubmitRequest.assignedToId());

        CalendarEventRequest calendarEventRequest = CalendarEventRequest.builder()
                .workspace(workspace)
                .requestedBy(user)
                .title(eventSubmitRequest.title())
                .description(eventSubmitRequest.description())
                .type(eventSubmitRequest.type())
                .assignedTo(assignee)
                .startAt(eventSubmitRequest.startAt())
                .endAt(eventSubmitRequest.endAt())
                .allDay(eventSubmitRequest.allDay())
                .build();
        CalendarEventRequest saved = calendarEventRequestRepository.save(calendarEventRequest);
        workspaceMemberRepository.findAllByWorkspaceIdAndRoleIn(workspaceId, java.util.List.of(Role.OWNER, Role.ADMIN))
                .stream()
                .map(WorkspaceMember::getUser)
                .filter(recipient -> !recipient.getId().equals(user.getId()))
                .forEach(recipient -> notificationService.createNotification(
                        recipient,
                        user,
                        com.k955.subnet.enums.Notification.Type.CALENDAR_REQUEST,
                        "Calendar request submitted",
                        user.getName() + " requested “" + saved.getTitle() + "” in " + workspace.getName() + ".",
                        NotificationReferenceType.CALENDAR_EVENT_REQUEST,
                        saved.getId(),
                        workspace,
                        null
                ));

        return workspaceCalendarRequestMapper.toEventSubmitResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventSubmitResponse> getMySubmittedRequests(UUID workspaceId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isWorkspaceMember = workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, userId);
        if(!isWorkspaceMember) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "Your Membership related to this Workspace was not found.");
        }

        return calendarEventRequestRepository
                .findAllByWorkspaceIdAndRequestedById(workspaceId, userId, pageable)
                .map(workspaceCalendarRequestMapper::toEventSubmitResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventSubmitResponse> getAllSubmittedRequests(UUID workspaceId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        WorkspaceMember workspaceMember = workspaceMemberRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Workspace Membership can't be loaded at the moment. Try Later!"
                ));

        Role role = workspaceMember.getRole();

        if(!rolePolicy.canEditEventStatus(role)) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "Only Owners/Admins can view submitted requests."
            );
        }

        return calendarEventRequestRepository
                .findAll(CalendarEventRequestSpecification.filterBy(workspaceId, RequestStatus.PENDING), pageable)
                .map(workspaceCalendarRequestMapper::toEventSubmitResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public EventSubmitResponse getSubmittedRequestById(UUID workspaceId, UUID requestId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        WorkspaceMember workspaceMember = workspaceMemberRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Workspace Membership can't be loaded at the moment. Try Later!"
                ));

        Role role = workspaceMember.getRole();

        CalendarEventRequest calendarEventRequest = calendarEventRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CALENDAR_EVENT_NOT_FOUND, "The Request Details can't be loaded at the moment. Try Later!"
                ));

        if (!calendarEventRequest.getWorkspace().getId().equals(workspaceId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.CALENDAR_EVENT_NOT_FOUND, "Event request not found"
            );
        }

        boolean isRequester = calendarEventRequest.getRequestedBy().getId().equals(userId);

        boolean isAdminOrOwner = rolePolicy.canEditEventStatus(role);

        if (!isRequester && !isAdminOrOwner) {
            throw new ResourceNotFoundException(
                    ErrorCode.CALENDAR_EVENT_NOT_FOUND, "Event request not found"
            );
        }

        return workspaceCalendarRequestMapper.toEventSubmitResponse(calendarEventRequest);
    }

    @Override
    @Transactional
    public EventSubmitResponse approveSubmittedRequest(UUID workspaceId, UUID requestId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        WorkspaceMember workspaceMember = workspaceMemberRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Workspace Membership can't be loaded at the moment. Try Later!"
                ));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "Your User Details can't be loaded at the moment. Try Again!"
                ));

        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_NOT_FOUND, "Your Workspace Details can't be loaded at the moment. Try Again!"
                ));

        Role role = workspaceMember.getRole();

        CalendarEventRequest calendarEventRequest = calendarEventRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CALENDAR_EVENT_NOT_FOUND, "The Request Details can't be loaded at the moment. Try Later!"
                ));

        if (!calendarEventRequest.getWorkspace().getId().equals(workspaceId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.CALENDAR_EVENT_NOT_FOUND, "Event request not found"
            );
        }

        if(!rolePolicy.canEditEventStatus(role)) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "Only Owners/Admins can approve requests."
            );
        }

        if (calendarEventRequest.getRequestStatus() != RequestStatus.PENDING) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "Only pending requests can be approved"
            );
        }

        User assignedTo = getWorkspaceAssignee(workspaceId, calendarEventRequest.getAssignedTo() != null
                ? calendarEventRequest.getAssignedTo().getId()
                : null);

        calendarEventRequest.setRequestStatus(RequestStatus.APPROVED);
        calendarEventRequest.setReviewedBy(user);
        calendarEventRequest.setReviewedAt(Instant.now());

        CalendarEventRequest saved = calendarEventRequestRepository.save(calendarEventRequest);

        CalendarEvent calendarEvent = CalendarEvent.builder()
                .title(saved.getTitle())
                .description(saved.getDescription())
                .scope(Scope.WORKSPACE)
                .type(saved.getType())
                .status(Status.SCHEDULED)
                .createdBy(saved.getRequestedBy())
                .personalOwner(saved.getRequestedBy())
                .workspace(workspace)
                .assignedTo(assignedTo)
                .approvedBy(saved.getReviewedBy())
                .startAt(saved.getStartAt())
                .endAt(saved.getEndAt())
                .allDay(saved.isAllDay())
                .build();
        calendarEventRepository.save(calendarEvent);

        notificationService.createNotification(
                saved.getRequestedBy(),
                user,
                com.k955.subnet.enums.Notification.Type.CALENDAR_REQUEST,
                "Calendar request approved",
                "Your request for “" + saved.getTitle() + "” was approved.",
                NotificationReferenceType.CALENDAR_EVENT_REQUEST,
                saved.getId(),
                workspace,
                null
        );
        if (assignedTo != null && !assignedTo.getId().equals(saved.getRequestedBy().getId())) {
            notificationService.createNotification(
                    assignedTo,
                    user,
                    com.k955.subnet.enums.Notification.Type.TASK_ASSIGNED,
                    "You were assigned a task",
                    "“" + saved.getTitle() + "” was added to the workspace calendar.",
                    NotificationReferenceType.CALENDAR_EVENT,
                    calendarEvent.getId(),
                    workspace,
                    null
            );
        }

        return workspaceCalendarRequestMapper.toEventSubmitResponse(saved);
    }

    @Override
    @Transactional
    public void rejectSubmittedRequest(UUID workspaceId, UUID requestId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        WorkspaceMember workspaceMember = workspaceMemberRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Workspace Membership can't be loaded at the moment. Try Later!"
                ));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "Your User Details can't be loaded at the moment. Try Again!"
                ));

        Role role = workspaceMember.getRole();

        CalendarEventRequest calendarEventRequest = calendarEventRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CALENDAR_EVENT_NOT_FOUND, "The Request Details can't be loaded at the moment. Try Later!"
                ));

        if(!rolePolicy.canEditEventStatus(role)) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "Only Owners/Admins can reject requests."
            );
        }

        if (!calendarEventRequest.getWorkspace().getId().equals(workspaceId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.CALENDAR_EVENT_NOT_FOUND, "Event request not found"
            );
        }

        if (calendarEventRequest.getRequestStatus() != RequestStatus.PENDING) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "Only pending requests can be rejected"
            );
        }

        calendarEventRequest.setRequestStatus(RequestStatus.REJECTED);
        calendarEventRequest.setReviewedBy(user);
        calendarEventRequest.setReviewedAt(Instant.now());

        calendarEventRequestRepository.save(calendarEventRequest);
        notificationService.createNotification(
                calendarEventRequest.getRequestedBy(),
                user,
                com.k955.subnet.enums.Notification.Type.CALENDAR_REQUEST,
                "Calendar request rejected",
                "Your request for “" + calendarEventRequest.getTitle() + "” was rejected.",
                NotificationReferenceType.CALENDAR_EVENT_REQUEST,
                calendarEventRequest.getId(),
                calendarEventRequest.getWorkspace(),
                null
        );
    }

    @Override
    @Transactional
    public void cancelSubmittedRequest(UUID workspaceId, UUID requestId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isWorkspaceMember = workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, userId);
        if(!isWorkspaceMember) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "Your Membership related to this Workspace was not found.");
        }

        CalendarEventRequest calendarEventRequest = calendarEventRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CALENDAR_EVENT_NOT_FOUND, "The Request Details can't be loaded at the moment. Try Later!"
                ));

        if (!calendarEventRequest.getWorkspace().getId().equals(workspaceId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.CALENDAR_EVENT_NOT_FOUND, "Event request not found"
            );
        }

        if (!calendarEventRequest.getRequestedBy().getId().equals(userId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.CALENDAR_EVENT_NOT_FOUND, "Event request not found"
            );
        }

        if (calendarEventRequest.getRequestStatus() != RequestStatus.PENDING) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "Only pending requests can be cancelled"
            );
        }

        calendarEventRequest.setRequestStatus(RequestStatus.CANCELLED);
        calendarEventRequestRepository.save(calendarEventRequest);
    }

    /// Util Methods

    private void validateEventTime(Instant startAt, Instant endAt) {
        if (startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "Event end time must be after start time"
            );
        }
    }

    private User getWorkspaceAssignee(UUID workspaceId, UUID assignedToId) {
        if (assignedToId == null) return null;

        return workspaceMemberRepository
                .findByWorkspaceIdAndUserId(workspaceId, assignedToId)
                .map(WorkspaceMember::getUser)
                .orElseThrow(() -> new BadRequestException(
                        ErrorCode.BAD_REQUEST, "Selected assignee is not a member of this workspace"
                ));
    }

}
