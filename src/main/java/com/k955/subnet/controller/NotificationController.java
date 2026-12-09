package com.k955.subnet.controller;

import com.k955.subnet.dtos.Notification.NotificationResponse;
import com.k955.subnet.dtos.Notification.UnreadCountResponse;
import com.k955.subnet.enums.Notification.Type;
import com.k955.subnet.service.NotificationService;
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
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> getMyNotifications(
            @RequestParam(required = false) Type type,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(notificationService.getMyNotifications(type, pageable));
    }

    @GetMapping("/{notificationId}")
    public ResponseEntity<NotificationResponse> getNotificationById(@PathVariable UUID notificationId) {
        return ResponseEntity.ok(notificationService.getNotificationById(notificationId));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCountResponse> getUnreadCount() {
        return ResponseEntity.ok(notificationService.getUnreadCount());
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<Void> markNotificationRead(@PathVariable UUID notificationId) {
        notificationService.markNotificationRead(notificationId);
        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllNotificationsRead() {
        notificationService.markAllNotificationsRead();
        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void> deleteNotification(@PathVariable UUID notificationId) {
        notificationService.deleteNotification(notificationId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> clearNotificationHistory() {
        notificationService.clearNotificationHistory();
        return ResponseEntity.noContent().build();
    }

}
