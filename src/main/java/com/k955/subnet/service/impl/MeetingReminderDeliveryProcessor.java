package com.k955.subnet.service.impl;

import com.k955.subnet.entity.MeetingReminderDelivery;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import com.k955.subnet.enums.MeetingReminderDelivery.Status;
import com.k955.subnet.enums.Notification.NotificationReferenceType;
import com.k955.subnet.enums.Notification.Type;
import com.k955.subnet.repository.MeetingReminderDeliveryRepository;
import com.k955.subnet.repository.WorkspaceMemberRepository;
import com.k955.subnet.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MeetingReminderDeliveryProcessor {

    private final MeetingReminderDeliveryRepository meetingReminderDeliveryRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final NotificationService notificationService;

    @Transactional
    public void process(UUID deliveryId) {
        MeetingReminderDelivery delivery = meetingReminderDeliveryRepository.findById(deliveryId).orElse(null);
        if (delivery == null || (delivery.getStatus() != Status.PENDING && delivery.getStatus() != Status.FAILED)) return;
        if (delivery.getScheduledAt().isAfter(Instant.now())) return;

        if (delivery.getMeeting().getStatus() != MeetingStatus.SCHEDULED
                || !workspaceMemberRepository.existsByWorkspaceIdAndUserId(
                delivery.getMeeting().getWorkspace().getId(), delivery.getRecipient().getId())) {
            delivery.setStatus(Status.CANCELLED);
            meetingReminderDeliveryRepository.save(delivery);
            return;
        }

        notificationService.createNotification(
                delivery.getRecipient(),
                null,
                Type.MEETING_REMINDER,
                "Meeting starting soon",
                delivery.getMeeting().getTitle() + " starts in about " + delivery.getReminderOffsetMinutes() + " minutes.",
                NotificationReferenceType.MEETING,
                delivery.getMeeting().getId(),
                delivery.getMeeting().getWorkspace(),
                null
        );
        delivery.setStatus(Status.SENT);
        delivery.setAttempts(delivery.getAttempts() + 1);
        delivery.setLastError(null);
        delivery.setSentAt(Instant.now());
        meetingReminderDeliveryRepository.save(delivery);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(UUID deliveryId, String error) {
        MeetingReminderDelivery delivery = meetingReminderDeliveryRepository.findById(deliveryId).orElse(null);
        if (delivery == null || delivery.getStatus() == Status.CANCELLED || delivery.getStatus() == Status.SENT) return;

        int attempts = delivery.getAttempts() + 1;
        long delaySeconds = Math.min(3600, 30L * (1L << Math.min(attempts - 1, 6)));
        delivery.setAttempts(attempts);
        delivery.setLastError(error == null ? "Unknown delivery error" : error);
        delivery.setScheduledAt(Instant.now().plusSeconds(delaySeconds));
        delivery.setStatus(Status.FAILED);
        meetingReminderDeliveryRepository.save(delivery);
    }
}
