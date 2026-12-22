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
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MeetingReminderDeliveryProcessor {

    private static final int MAX_ATTEMPTS = 5;

    private final MeetingReminderDeliveryRepository meetingReminderDeliveryRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final NotificationService notificationService;

    @Transactional
    public void process(UUID deliveryId) {
        int claimed = meetingReminderDeliveryRepository.claimIfDue(
                deliveryId,
                List.of(Status.PENDING, Status.FAILED),
                Status.PROCESSING,
                Instant.now()
        );
        if (claimed != 1) return;

        MeetingReminderDelivery delivery = meetingReminderDeliveryRepository.findById(deliveryId).orElse(null);
        if (delivery == null) return;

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
    public void recordFailure(UUID deliveryId) {
        MeetingReminderDelivery delivery = meetingReminderDeliveryRepository.findById(deliveryId).orElse(null);
        if (delivery == null || delivery.getStatus() == Status.CANCELLED || delivery.getStatus() == Status.SENT) return;

        int attempts = delivery.getAttempts() + 1;
        delivery.setAttempts(attempts);
        delivery.setLastError("Reminder notification delivery failed.");
        if (attempts >= MAX_ATTEMPTS) {
            delivery.setStatus(Status.ABANDONED);
        } else {
            long delaySeconds = Math.min(3600, 30L * (1L << Math.min(attempts - 1, 6)));
            delivery.setScheduledAt(Instant.now().plusSeconds(delaySeconds));
            delivery.setStatus(Status.FAILED);
        }
        meetingReminderDeliveryRepository.save(delivery);
    }
}
