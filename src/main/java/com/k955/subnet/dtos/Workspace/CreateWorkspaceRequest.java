package com.k955.subnet.dtos.Workspace;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateWorkspaceRequest(
        @NotBlank @Size(max = 225, message = "Workspace name cannot exceed 225 characters.") String name,
        @Size(max = 2000, message = "Workspace description cannot exceed 2,000 characters.")
        String description
) {
}
