package com.k955.subnet.dtos.WorkspaceCalendar;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UpdateAssigneeRequest(
        @NotNull(message = "Assignee is required") UUID assignedToId
) {
}
