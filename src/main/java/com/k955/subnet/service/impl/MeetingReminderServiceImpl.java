package com.k955.subnet.service.impl;

import com.k955.subnet.entity.Meeting;
import com.k955.subnet.entity.MeetingReminderDelivery;
import com.k955.subnet.entity.WorkspaceMember;
import com.k955.subnet.enums.MeetingReminderDelivery.Status;
import com.k955.subnet.enums.WorkspaceMember.Role;
import com.k955.subnet.repository.MeetingReminderDeliveryRepository;
import com.k955.subnet.repository.WorkspaceMemberRepository;
import com.k955.subnet.service.MeetingReminderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MeetingReminderServiceImpl implements MeetingReminderService {

    private static final int REMINDER_OFFSET_MINUTES = 10;
    private static final int BATCH_SIZE = 100;

    private final MeetingReminderDeliveryRepository meetingReminderDeliveryRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final MeetingReminderDeliveryProcessor deliveryProcessor;

    @Override
    @Transactional
    public void scheduleForMeeting(Meeting meeting) {
        List<WorkspaceMember> members = workspaceMemberRepository.findAllByWorkspaceIdAndRoleIn(
                meeting.getWorkspace().getId(), List.of(Role.OWNER, Role.ADMIN, Role.MEMBER)
        );
        Instant sendAt = meeting.getScheduledAt().minus(REMINDER_OFFSET_MINUTES, ChronoUnit.MINUTES);

        for (WorkspaceMember member : members) {
            UUID recipientId = member.getUser().getId();
            MeetingReminderDelivery delivery = meetingReminderDeliveryRepository
                    .findByMeetingIdAndRecipientIdAndReminderOffsetMinutes(
                            meeting.getId(), recipientId, REMINDER_OFFSET_MINUTES
                    )
                    .orElseGet(() -> MeetingReminderDelivery.builder()
                            .meeting(meeting)
                            .recipient(member.getUser())
                            .reminderOffsetMinutes(REMINDER_OFFSET_MINUTES)
                            .build());
            delivery.setScheduledAt(sendAt);
            delivery.setStatus(Status.PENDING);
            delivery.setAttempts(0);
            delivery.setLastError(null);
            delivery.setSentAt(null);
            meetingReminderDeliveryRepository.save(delivery);
        }
    }

    @Override
    @Transactional
    public void cancelForMeeting(UUID meetingId) {
        meetingReminderDeliveryRepository.findAllByMeetingIdAndStatusIn(
                        meetingId, List.of(Status.PENDING, Status.FAILED)
                )
                .forEach(delivery -> delivery.setStatus(Status.CANCELLED));
    }

    @Override
    @Scheduled(fixedDelayString = "${app.notifications.meeting-reminder-poll-interval:30000}")
    public void processDueReminders() {
        List<Status> statuses = List.of(Status.PENDING, Status.FAILED);
        meetingReminderDeliveryRepository.findAllByStatusInAndScheduledAtLessThanEqual(
                        statuses, Instant.now(), PageRequest.of(0, BATCH_SIZE)
                ).forEach(delivery -> {
                    try {
                        deliveryProcessor.process(delivery.getId());
                    } catch (RuntimeException exception) {
                        log.error("Meeting reminder delivery failed: deliveryId={}", delivery.getId(), exception);
                        deliveryProcessor.recordFailure(delivery.getId());
                    }
                });
    }
}
