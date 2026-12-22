package com.k955.subnet.service.event;

import com.k955.subnet.dtos.Notification.NotificationResponse;

public record NotificationCreatedEvent(
        String recipientEmail,
        NotificationResponse notification
) {
}
