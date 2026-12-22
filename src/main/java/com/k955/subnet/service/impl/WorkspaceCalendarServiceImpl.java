package com.k955.subnet.service.impl;

import com.k955.subnet.Util.RolePolicy;
import com.k955.subnet.dtos.WorkspaceCalendar.*;
import com.k955.subnet.entity.CalendarEvent;
import com.k955.subnet.entity.User;
import com.k955.subnet.entity.Workspace;
import com.k955.subnet.entity.WorkspaceMember;
import com.k955.subnet.enums.Calendar.Scope;
import com.k955.subnet.enums.Calendar.Type;
import com.k955.subnet.enums.WorkspaceMember.Role;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ForbiddenException;
import com.k955.subnet.exception.ForbiddenException;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.WorkspaceCalendarMapper;
import com.k955.subnet.repository.CalendarEventRepository;
import com.k955.subnet.repository.UserRepository;
import com.k955.subnet.repository.WorkspaceMemberRepository;
import com.k955.subnet.repository.WorkspaceRepository;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.WorkspaceCalendarService;
import com.k955.subnet.service.NotificationService;
import com.k955.subnet.enums.Notification.NotificationReferenceType;
import com.k955.subnet.specification.WorkspaceCalendarSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkspaceCalendarServiceImpl implements WorkspaceCalendarService {

    private final CalendarEventRepository calendarEventRepository;
    private final JwtAuthUtil jwtAuthUtil;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;
    private final WorkspaceCalendarMapper workspaceCalendarMapper;
    private final RolePolicy rolePolicy;
    private final NotificationService notificationService;

    @Override
    @Transactional(readOnly = true)
    public Page<WorkspaceEventResponse> getWorkspaceEvents(UUID workspaceId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isWorkspaceMember = workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, userId);
        if(!isWorkspaceMember) {
            throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "You must be a workspace member to view this calendar.");
        }

        return calendarEventRepository
                .findAll(WorkspaceCalendarSpecification.filterBy(workspaceId), pageable)
                .map(workspaceCalendarMapper::toWorkspaceEventResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkspaceEventResponse getWorkspaceEventById(UUID workspaceId, UUID eventId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isWorkspaceMember = workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, userId);
        if(!isWorkspaceMember) {
            throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "You must be a workspace member to view this calendar event.");
        }

        CalendarEvent calendarEvent = calendarEventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.EVENT_NOT_FOUND, "The Event Details can't be loaded at the moment. Try Again!"
                ));

        if (calendarEvent.getScope() != Scope.WORKSPACE || !calendarEvent.getWorkspace().getId().equals(workspaceId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.EVENT_NOT_FOUND, "Event not found"
            );
        }

        return workspaceCalendarMapper.toWorkspaceEventResponse(calendarEvent);
    }

    @Override
    @Transactional
    public WorkspaceEventResponse createWorkspaceEvent(UUID workspaceId, WorkspaceEventRequest workspaceEventRequest) {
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

        validateEventTime(workspaceEventRequest.startAt(), workspaceEventRequest.endAt());

        Role role = workspaceMember.getRole();

        if (workspaceEventRequest.type() == Type.MEETING && !rolePolicy.canManageMeetings(role)) {
            throw new ForbiddenException(ErrorCode.MEETING_ACCESS_DENIED, "Only workspace owners and admins can create meeting events.");
        }

        if(!rolePolicy.canCreateWorkspaceEvent(role)) {
            throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "Only workspace owners and admins can create calendar events directly.");
        }

        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_NOT_FOUND, "Your Workspace Details can't be loaded at the moment. Try Again!"
                ));

        if (workspaceEventRequest.type() != Type.TASK && workspaceEventRequest.assignedToId() != null) {
            throw new BadRequestException(
                    ErrorCode.ASSIGNMENT_NOT_ALLOWED, "Only workspace tasks can have an assignee."
            );
        }

        User assignedTo = getWorkspaceAssignee(workspaceId, workspaceEventRequest.assignedToId());

        CalendarEvent calendarEvent = CalendarEvent.builder()
                .title(workspaceEventRequest.title())
                .description(workspaceEventRequest.description())
                .scope(Scope.WORKSPACE)
                .type(workspaceEventRequest.type())
                .createdBy(user)
                .workspace(workspace)
                .assignedTo(assignedTo)
                .allDay(workspaceEventRequest.allDay())
                .startAt(workspaceEventRequest.startAt())
                .endAt(workspaceEventRequest.endAt())
                .build();
        CalendarEvent saved = calendarEventRepository.save(calendarEvent);
        if (assignedTo != null && !assignedTo.getId().equals(user.getId())) {
            notificationService.createNotification(
                    assignedTo,
                    user,
                    com.k955.subnet.enums.Notification.Type.TASK_ASSIGNED,
                    "You were assigned a task",
                    "“" + saved.getTitle() + "” was added to the workspace calendar.",
                    NotificationReferenceType.CALENDAR_EVENT,
                    saved.getId(),
                    workspace,
                    null
            );
        }

        return workspaceCalendarMapper.toWorkspaceEventResponse(saved);
    }

    @Override
    @Transactional
    public WorkspaceEventResponse updateWorkspaceEvent(
            UUID workspaceId, UpdateWorkspaceEventRequest updateWorkspaceEventRequest, UUID eventId
    ) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isWorkspaceMember = workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, userId);
        if(!isWorkspaceMember) {
            throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "You must be a workspace member to update this calendar event.");
        }

        CalendarEvent calendarEvent = calendarEventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.EVENT_NOT_FOUND, "The Event Details can't be loaded at the moment. Try Again!"
                ));

        if (calendarEvent.getScope() != Scope.WORKSPACE || !calendarEvent.getWorkspace().getId().equals(workspaceId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.EVENT_NOT_FOUND, "Event not found"
            );
        }

        if(!calendarEvent.getCreatedBy().getId().equals(userId)) {
            throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "You are not allowed to edit this event.");
        }

        if(updateWorkspaceEventRequest.title() != null && !updateWorkspaceEventRequest.title().isBlank()) {
            calendarEvent.setTitle(updateWorkspaceEventRequest.title());
        }

        if (updateWorkspaceEventRequest.description() != null) {
            calendarEvent.setDescription(
                    updateWorkspaceEventRequest.description().isBlank() ? null : updateWorkspaceEventRequest.description()
            );
        }

        if (updateWorkspaceEventRequest.type() != null) {
            if (updateWorkspaceEventRequest.type() != Type.TASK && calendarEvent.getAssignedTo() != null) {
                throw new BadRequestException(
                        ErrorCode.ASSIGNMENT_NOT_ALLOWED, "Remove the assignee before changing this event to a non-task."
                );
            }
            calendarEvent.setType(updateWorkspaceEventRequest.type());
        }

        if(updateWorkspaceEventRequest.status() != null) {
            calendarEvent.setStatus(updateWorkspaceEventRequest.status());
        }

        if(updateWorkspaceEventRequest.startAt() != null) {
            calendarEvent.setStartAt(updateWorkspaceEventRequest.startAt());
        }

        if(updateWorkspaceEventRequest.endAt() != null) {
            calendarEvent.setEndAt(updateWorkspaceEventRequest.endAt());
        }

        if(updateWorkspaceEventRequest.allDay() != null) {
            calendarEvent.setAllDay(updateWorkspaceEventRequest.allDay());
        }

        validateEventTime(calendarEvent.getStartAt(), calendarEvent.getEndAt());

        CalendarEvent saved = calendarEventRepository.save(calendarEvent);

        return workspaceCalendarMapper.toWorkspaceEventResponse(saved);
    }

    @Override
    @Transactional
    public void deleteWorkspaceEvent(UUID workspaceId, UUID eventId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        WorkspaceMember workspaceMember = workspaceMemberRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Workspace Membership can't be loaded at the moment. Try Later!"
                ));

        Role role = workspaceMember.getRole();

        CalendarEvent calendarEvent = calendarEventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.EVENT_NOT_FOUND, "The Event Details can't be loaded at the moment. Try Again!"
                ));

        if (calendarEvent.getScope() != Scope.WORKSPACE || !calendarEvent.getWorkspace().getId().equals(workspaceId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.EVENT_NOT_FOUND, "Event not found"
            );
        }

        if (!calendarEvent.getCreatedBy().getId().equals(userId) && role != Role.OWNER && role != Role.ADMIN) {
            throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "You are not allowed to delete this event.");
        }

        calendarEventRepository.delete(calendarEvent);
    }

    @Override
    @Transactional
    public WorkspaceEventResponse updateAssignee(UUID workspaceId, UUID eventId, UpdateAssigneeRequest updateAssigneeRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        WorkspaceMember workspaceMember = workspaceMemberRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Workspace Membership can't be loaded at the moment. Try Later!"
                ));

        if (!rolePolicy.canCreateWorkspaceEvent(workspaceMember.getRole())) {
            throw new ForbiddenException(
                    ErrorCode.WORKSPACE_ROLE_REQUIRED, "Only workspace owners and admins can assign workspace tasks."
            );
        }

        CalendarEvent calendarEvent = calendarEventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.EVENT_NOT_FOUND, "The Event Details can't be loaded at the moment. Try Again!"
                ));

        if (calendarEvent.getScope() != Scope.WORKSPACE || calendarEvent.getWorkspace() == null
                || !calendarEvent.getWorkspace().getId().equals(workspaceId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.EVENT_NOT_FOUND, "Event not found"
            );
        }

        if (calendarEvent.getType() != Type.TASK) {
            throw new BadRequestException(
                    ErrorCode.ASSIGNMENT_NOT_ALLOWED, "Only workspace tasks can have an assignee."
            );
        }

        User previousAssignee = calendarEvent.getAssignedTo();
        User assignee = getWorkspaceAssignee(workspaceId, updateAssigneeRequest.assignedToId());

        calendarEvent.setAssignedTo(assignee);

        CalendarEvent saved = calendarEventRepository.save(calendarEvent);
        User actor = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found."));
        if (assignee != null && (previousAssignee == null || !previousAssignee.getId().equals(assignee.getId()))
                && !assignee.getId().equals(actor.getId())) {
            notificationService.createNotification(
                    assignee,
                    actor,
                    com.k955.subnet.enums.Notification.Type.TASK_ASSIGNED,
                    "You were assigned a task",
                    "“" + saved.getTitle() + "” was assigned to you.",
                    NotificationReferenceType.CALENDAR_EVENT,
                    saved.getId(),
                    saved.getWorkspace(),
                    null
            );
        }
        if (previousAssignee != null && (assignee == null || !previousAssignee.getId().equals(assignee.getId()))
                && !previousAssignee.getId().equals(actor.getId())) {
            notificationService.createNotification(
                    previousAssignee,
                    actor,
                    com.k955.subnet.enums.Notification.Type.TASK_ASSIGNED,
                    "Task assignment changed",
                    "“" + saved.getTitle() + "” is no longer assigned to you.",
                    NotificationReferenceType.CALENDAR_EVENT,
                    saved.getId(),
                    saved.getWorkspace(),
                    null
            );
        }

        return workspaceCalendarMapper.toWorkspaceEventResponse(saved);
    }

    @Override
    @Transactional
    public WorkspaceEventResponse removeAssignee(UUID workspaceId, UUID eventId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        WorkspaceMember workspaceMember = workspaceMemberRepository
                .findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Workspace Membership can't be loaded at the moment. Try Later!"
                ));

        if (!rolePolicy.canCreateWorkspaceEvent(workspaceMember.getRole())) {
            throw new ForbiddenException(
                    ErrorCode.WORKSPACE_ROLE_REQUIRED, "Only workspace owners and admins can assign workspace tasks."
            );
        }

        CalendarEvent calendarEvent = calendarEventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.EVENT_NOT_FOUND, "The Event Details can't be loaded at the moment. Try Again!"
                ));

        if (calendarEvent.getScope() != Scope.WORKSPACE || calendarEvent.getWorkspace() == null
                || !calendarEvent.getWorkspace().getId().equals(workspaceId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.EVENT_NOT_FOUND, "Event not found"
            );
        }

        if (calendarEvent.getType() != Type.TASK) {
            throw new BadRequestException(
                    ErrorCode.ASSIGNMENT_NOT_ALLOWED, "Only workspace tasks can have an assignee."
            );
        }

        User previousAssignee = calendarEvent.getAssignedTo();
        calendarEvent.setAssignedTo(null);

        CalendarEvent saved = calendarEventRepository.save(calendarEvent);
        if (previousAssignee != null && !previousAssignee.getId().equals(userId)) {
            User actor = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found."));
            notificationService.createNotification(
                    previousAssignee,
                    actor,
                    com.k955.subnet.enums.Notification.Type.TASK_ASSIGNED,
                    "Task assignment removed",
                    "“" + saved.getTitle() + "” is no longer assigned to you.",
                    NotificationReferenceType.CALENDAR_EVENT,
                    saved.getId(),
                    saved.getWorkspace(),
                    null
            );
        }

        return workspaceCalendarMapper.toWorkspaceEventResponse(saved);
    }

    /// Util Methods

    private void validateEventTime(Instant startAt, Instant endAt) {
        if (startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw new BadRequestException(
                    ErrorCode.INVALID_EVENT_TIME_RANGE, "Event end time must be after start time."
            );
        }
    }

    private User getWorkspaceAssignee(UUID workspaceId, UUID assignedToId) {
        if (assignedToId == null) return null;

        return workspaceMemberRepository
                .findByWorkspaceIdAndUserId(workspaceId, assignedToId)
                .map(WorkspaceMember::getUser)
                .orElseThrow(() -> new BadRequestException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "The selected assignee must belong to this workspace."
                ));
    }

}
