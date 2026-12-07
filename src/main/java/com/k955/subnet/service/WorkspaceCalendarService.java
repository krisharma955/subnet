package com.k955.subnet.service;

import com.k955.subnet.dtos.WorkspaceCalendar.UpdateAssigneeRequest;
import com.k955.subnet.dtos.WorkspaceCalendar.UpdateWorkspaceEventRequest;
import com.k955.subnet.dtos.WorkspaceCalendar.WorkspaceEventRequest;
import com.k955.subnet.dtos.WorkspaceCalendar.WorkspaceEventResponse;
import jakarta.validation.Valid;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

public interface WorkspaceCalendarService {

    Page<WorkspaceEventResponse> getWorkspaceEvents(UUID workspaceId, Pageable pageable);

    WorkspaceEventResponse getWorkspaceEventById(UUID workspaceId, UUID eventId);

    WorkspaceEventResponse createWorkspaceEvent(UUID workspaceId, @Valid WorkspaceEventRequest workspaceEventRequest);

    WorkspaceEventResponse updateWorkspaceEvent(UUID workspaceId, @Valid UpdateWorkspaceEventRequest updateWorkspaceEventRequest, UUID eventId);

    void deleteWorkspaceEvent(UUID workspaceId, UUID eventId);

    WorkspaceEventResponse updateAssignee(UUID workspaceId, UUID eventId, @Valid UpdateAssigneeRequest updateAssigneeRequest);

    WorkspaceEventResponse removeAssignee(UUID workspaceId, UUID eventId);

}
