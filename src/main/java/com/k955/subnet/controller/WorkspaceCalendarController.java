package com.k955.subnet.controller;

import com.k955.subnet.dtos.WorkspaceCalendar.UpdateAssigneeRequest;
import com.k955.subnet.dtos.WorkspaceCalendar.UpdateWorkspaceEventRequest;
import com.k955.subnet.dtos.WorkspaceCalendar.WorkspaceEventRequest;
import com.k955.subnet.dtos.WorkspaceCalendar.WorkspaceEventResponse;
import com.k955.subnet.service.WorkspaceCalendarService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/calendar/workspaces")
@RequiredArgsConstructor
public class WorkspaceCalendarController {

    private final WorkspaceCalendarService workspaceCalendarService;

    @GetMapping("/{workspaceId}/events")
    public ResponseEntity<Page<WorkspaceEventResponse>> getWorkspaceEvents(
            @PathVariable UUID workspaceId,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(workspaceCalendarService.getWorkspaceEvents(workspaceId, pageable));
    }

    @GetMapping("/{workspaceId}/events/{eventId}")
    public ResponseEntity<WorkspaceEventResponse> getWorkspaceEventById(
            @PathVariable UUID workspaceId, @PathVariable UUID eventId
    ) {
        return ResponseEntity.ok(workspaceCalendarService.getWorkspaceEventById(workspaceId, eventId));
    }

    @PostMapping("/{workspaceId}/events")
    public ResponseEntity<WorkspaceEventResponse> createWorkspaceEvent(
            @PathVariable UUID workspaceId, @Valid @RequestBody WorkspaceEventRequest workspaceEventRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workspaceCalendarService.createWorkspaceEvent(workspaceId, workspaceEventRequest));
    }

    @PatchMapping("/{workspaceId}/events/{eventId}")
    public ResponseEntity<WorkspaceEventResponse> updateWorkspaceEvent(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody UpdateWorkspaceEventRequest updateWorkspaceEventRequest,
            @PathVariable UUID eventId
    ) {
        return ResponseEntity.ok(workspaceCalendarService.updateWorkspaceEvent(workspaceId, updateWorkspaceEventRequest, eventId));
    }

    @DeleteMapping("/{workspaceId}/events/{eventId}")
    public ResponseEntity<Void> deleteWorkspaceEvent(@PathVariable UUID workspaceId, @PathVariable UUID eventId) {
        workspaceCalendarService.deleteWorkspaceEvent(workspaceId, eventId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{workspaceId}/events/{eventId}/assignee")
    public ResponseEntity<WorkspaceEventResponse> updateAssignee(
            @PathVariable UUID workspaceId, @PathVariable UUID eventId,
            @Valid @RequestBody UpdateAssigneeRequest updateAssigneeRequest
    ) {
        return ResponseEntity.ok(workspaceCalendarService.updateAssignee(workspaceId, eventId, updateAssigneeRequest));
    }

    @DeleteMapping("/{workspaceId}/events/{eventId}/assignee")
    public ResponseEntity<WorkspaceEventResponse> removeAssignee(@PathVariable UUID workspaceId, @PathVariable UUID eventId) {
        return ResponseEntity.ok(workspaceCalendarService.removeAssignee(workspaceId, eventId));
    }

}
