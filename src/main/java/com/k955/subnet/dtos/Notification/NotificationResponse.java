package com.k955.subnet.dtos.Notification;

import com.k955.subnet.enums.Notification.NotificationReferenceType;
import com.k955.subnet.enums.Notification.Type;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        UUID actorId,
        String actorName,
        String actorAvatarUrl,
        Type type,
        String title,
        String body,
        NotificationReferenceType notificationReferenceType,
        UUID referenceId,
        UUID workspaceId,
        UUID channelId,
        boolean isRead,
        Instant readAt,
        Instant createdAt
) {
}
