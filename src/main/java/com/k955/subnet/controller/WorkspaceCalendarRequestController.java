package com.k955.subnet.controller;

import com.k955.subnet.dtos.WorkspaceCalendar.EventSubmitRequest;
import com.k955.subnet.dtos.WorkspaceCalendar.EventSubmitResponse;
import com.k955.subnet.service.WorkspaceCalendarRequestService;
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
public class WorkspaceCalendarRequestController {

    private final WorkspaceCalendarRequestService workspaceCalendarRequestService;

    @PostMapping("/{workspaceId}/requests")
    public ResponseEntity<EventSubmitResponse> submitEventRequest(
            @PathVariable UUID workspaceId, @Valid @RequestBody EventSubmitRequest eventSubmitRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workspaceCalendarRequestService.submitEventRequest(workspaceId, eventSubmitRequest));
    }

    @GetMapping("/{workspaceId}/requests/me")
    public ResponseEntity<Page<EventSubmitResponse>> getMySubmittedRequests(
            @PathVariable UUID workspaceId,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(workspaceCalendarRequestService.getMySubmittedRequests(workspaceId, pageable));
    }

    @GetMapping("/{workspaceId}/requests")
    public ResponseEntity<Page<EventSubmitResponse>> getAllSubmittedRequests(
            @PathVariable UUID workspaceId,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(workspaceCalendarRequestService.getAllSubmittedRequests(workspaceId, pageable));
    }

    @GetMapping("/{workspaceId}/requests/{requestId}")
    public ResponseEntity<EventSubmitResponse> getSubmittedRequestById(
            @PathVariable UUID workspaceId, @PathVariable UUID requestId
    ) {
        return ResponseEntity.ok(workspaceCalendarRequestService.getSubmittedRequestById(workspaceId, requestId));
    }

    @PostMapping("/{workspaceId}/requests/{requestId}/approve")
    public ResponseEntity<EventSubmitResponse> approveSubmittedRequest(
            @PathVariable UUID workspaceId, @PathVariable UUID requestId
    ) {
        return ResponseEntity.ok(workspaceCalendarRequestService.approveSubmittedRequest(workspaceId, requestId));
    }

    @PostMapping("/{workspaceId}/requests/{requestId}/reject")
    public ResponseEntity<Void> rejectSubmittedRequest(
            @PathVariable UUID workspaceId, @PathVariable UUID requestId
    ) {
        workspaceCalendarRequestService.rejectSubmittedRequest(workspaceId, requestId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{workspaceId}/requests/{requestId}")
    public ResponseEntity<Void> cancelSubmittedRequest(
            @PathVariable UUID workspaceId, @PathVariable UUID requestId
    ) {
        workspaceCalendarRequestService.cancelSubmittedRequest(workspaceId, requestId);
        return ResponseEntity.noContent().build();
    }

}
