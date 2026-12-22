package com.k955.subnet.repository;

import com.k955.subnet.entity.MeetingReminderDelivery;
import com.k955.subnet.enums.MeetingReminderDelivery.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeetingReminderDeliveryRepository extends JpaRepository<MeetingReminderDelivery, UUID> {

    Optional<MeetingReminderDelivery> findByMeetingIdAndRecipientIdAndReminderOffsetMinutes(
            UUID meetingId, UUID recipientId, int reminderOffsetMinutes
    );

    List<MeetingReminderDelivery> findAllByMeetingIdAndStatus(UUID meetingId, Status status);

    List<MeetingReminderDelivery> findAllByMeetingIdAndStatusIn(UUID meetingId, List<Status> statuses);

    Page<MeetingReminderDelivery> findAllByStatusInAndScheduledAtLessThanEqual(
            List<Status> statuses, Instant now, Pageable pageable
    );

    @Modifying
    @Query("update MeetingReminderDelivery d set d.status = :processing " +
            "where d.id = :id and d.status in :claimableStatuses and d.scheduledAt <= :now")
    int claimIfDue(
            @Param("id") UUID id,
            @Param("claimableStatuses") List<Status> claimableStatuses,
            @Param("processing") Status processing,
            @Param("now") Instant now
    );
}
