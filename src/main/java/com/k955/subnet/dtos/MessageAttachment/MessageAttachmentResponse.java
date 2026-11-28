package com.k955.subnet.dtos.MessageAttachment;

import com.k955.subnet.dtos.Message.MessageResponse;
import com.k955.subnet.dtos.User.UserProfileResponse;

import java.time.Instant;
import java.util.UUID;

public record MessageAttachmentResponse(
        UUID id,
        MessageResponse message,
        UserProfileResponse uploadedBy,
        String originalFileName,
        String contentType,
        Long fileSize,
        Instant createdAt
) {
}
