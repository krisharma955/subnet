package com.k955.subnet.repository;

import com.k955.subnet.entity.MeetingParticipant;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MeetingParticipantRepository extends JpaRepository<MeetingParticipant, UUID> {

    Optional<MeetingParticipant> findByMeetingIdAndUserId(UUID meetingId, UUID userId);

    long countByMeetingId(UUID meetingId);

    List<MeetingParticipant> findAllByMeetingId(UUID meetingId);

    @Query("SELECT mp FROM MeetingParticipant mp JOIN FETCH mp.user WHERE mp.meeting.id = :meetingId ORDER BY mp.createdAt ASC")
    List<MeetingParticipant> findAllByMeetingIdWithUser(@Param("meetingId") UUID meetingId);

    @Query("SELECT mp FROM MeetingParticipant mp JOIN FETCH mp.meeting m " +
           "WHERE m.workspace.id = :workspaceId AND m.status = :status AND mp.user.id = :userId")
    List<MeetingParticipant> findAllByWorkspaceAndStatusAndUser(
            @Param("workspaceId") UUID workspaceId,
            @Param("status") MeetingStatus status,
            @Param("userId") UUID userId
    );
}
