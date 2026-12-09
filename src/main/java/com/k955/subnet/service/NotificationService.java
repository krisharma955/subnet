package com.k955.subnet.service;

import com.k955.subnet.dtos.Notification.NotificationResponse;
import com.k955.subnet.dtos.Notification.UnreadCountResponse;
import com.k955.subnet.enums.Notification.Type;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface NotificationService {

    Page<NotificationResponse> getMyNotifications(Type type, Pageable pageable);

    NotificationResponse getNotificationById(UUID notificationId);

    UnreadCountResponse getUnreadCount();

    void markNotificationRead(UUID notificationId);

    void deleteNotification(UUID notificationId);

    void clearNotificationHistory();

    void markAllNotificationsRead();

}
