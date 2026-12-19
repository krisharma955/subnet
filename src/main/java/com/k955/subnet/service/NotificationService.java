package com.k955.subnet.service;

import com.k955.subnet.dtos.Notification.NotificationResponse;
import com.k955.subnet.dtos.Notification.UnreadCountResponse;
import com.k955.subnet.entity.Channel;
import com.k955.subnet.entity.User;
import com.k955.subnet.entity.Workspace;
import com.k955.subnet.enums.Notification.NotificationReferenceType;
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

    void createNotification(User recipient, User actor, Type type, String title, String description,
            NotificationReferenceType notificationReferenceType, UUID referenceId, Workspace workspace, Channel channel);

}
