package com.k955.subnet.service.impl;

import com.k955.subnet.dtos.Notification.NotificationResponse;
import com.k955.subnet.dtos.Notification.UnreadCountResponse;
import com.k955.subnet.entity.Channel;
import com.k955.subnet.entity.Notification;
import com.k955.subnet.entity.User;
import com.k955.subnet.entity.Workspace;
import com.k955.subnet.enums.Notification.NotificationReferenceType;
import com.k955.subnet.enums.Notification.Type;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.NotificationMapper;
import com.k955.subnet.repository.NotificationRepository;
import com.k955.subnet.repository.UserRepository;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.NotificationService;
import com.k955.subnet.service.event.NotificationCreatedEvent;
import com.k955.subnet.specification.NotificationSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final UserRepository userRepository;
    private final JwtAuthUtil jwtAuthUtil;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getMyNotifications(Type type, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        return notificationRepository
                .findAll(NotificationSpecification.filterBy(userId, type), pageable)
                .map(notificationMapper::toNotificationResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationResponse getNotificationById(UUID notificationId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.NOTIFICATION_NOT_FOUND, "The Notification Details can't be loaded at the moment."
                ));

        if(!notification.getRecipient().getId().equals(userId)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "Notification Not Found!");
        }

        return notificationMapper.toNotificationResponse(notification);
    }

    @Override
    @Transactional(readOnly = true)
    public UnreadCountResponse getUnreadCount() {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        long unreadCount = notificationRepository.countByRecipientIdAndIsReadFalse(userId);
        return new UnreadCountResponse(unreadCount);
    }

    @Override
    @Transactional
    public void markNotificationRead(UUID notificationId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.NOTIFICATION_NOT_FOUND, "The Notification Details can't be loaded at the moment."
                ));

        if(!notification.getRecipient().getId().equals(userId)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "Notification Not Found!");
        }

        notification.setRead(true);
        notification.setReadAt(Instant.now());

        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void markAllNotificationsRead() {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        List<Notification> notifications = notificationRepository.findAllByRecipientId(userId);
        for(Notification notification : notifications) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }
    }

    @Override
    @Transactional
    public void deleteNotification(UUID notificationId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.NOTIFICATION_NOT_FOUND, "The Notification Details can't be loaded at the moment."
                ));

        if(!notification.getRecipient().getId().equals(userId)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "Notification Not Found!");
        }

        notificationRepository.delete(notification);
    }

    @Override
    @Transactional
    public void clearNotificationHistory() {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        notificationRepository.deleteAllByRecipientId(userId);
    }

    @Override
    @Transactional
    public void createNotification(
            User recipient, User actor, Type type, String title, String description,
            NotificationReferenceType notificationReferenceType, UUID referenceId, Workspace workspace, Channel channel
    ) {
        Notification notification = Notification.builder()
                .recipient(recipient)
                .actor(actor)
                .type(type)
                .title(title)
                .description(description)
                .notificationReferenceType(notificationReferenceType)
                .referenceId(referenceId)
                .workspace(workspace)
                .channel(channel)
                .isRead(false)
                .build();
        Notification saved = notificationRepository.save(notification);
        eventPublisher.publishEvent(new NotificationCreatedEvent(
                recipient.getEmail(),
                notificationMapper.toNotificationResponse(saved)
        ));
    }

}
