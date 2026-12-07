package com.k955.subnet.service;

import com.k955.subnet.dtos.WorkspaceCalendar.EventSubmitRequest;
import com.k955.subnet.dtos.WorkspaceCalendar.EventSubmitResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface WorkspaceCalendarRequestService {

    EventSubmitResponse submitEventRequest(UUID workspaceId, @Valid EventSubmitRequest eventSubmitRequest);

    Page<EventSubmitResponse> getMySubmittedRequests(UUID workspaceId, Pageable pageable);

    Page<EventSubmitResponse> getAllSubmittedRequests(UUID workspaceId, Pageable pageable);

    EventSubmitResponse getSubmittedRequestById(UUID workspaceId, UUID requestId);

    EventSubmitResponse approveSubmittedRequest(UUID workspaceId, UUID requestId);

    void rejectSubmittedRequest(UUID workspaceId, UUID requestId);

    void cancelSubmittedRequest(UUID workspaceId, UUID requestId);

}
