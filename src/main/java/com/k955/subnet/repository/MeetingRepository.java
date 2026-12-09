package com.k955.subnet.repository;

import com.k955.subnet.entity.Meeting;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MeetingRepository extends JpaRepository<Meeting, UUID>, JpaSpecificationExecutor<Meeting> {

    Optional<Meeting> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    @Query("SELECT m FROM Meeting m LEFT JOIN FETCH m.host LEFT JOIN FETCH m.calendarEvent WHERE m.id = :id AND m.workspace.id = :workspaceId")
    Optional<Meeting> findByIdAndWorkspaceIdWithDetails(@Param("id") UUID id, @Param("workspaceId") UUID workspaceId);

    Optional<Meeting> findByRoomName(String roomName);

    Page<Meeting> findAllByWorkspaceIdAndStatus(UUID workspaceId, MeetingStatus status, Pageable pageable);

    List<Meeting> findAllByWorkspaceIdAndStatus(UUID workspaceId, MeetingStatus status);

    List<Meeting> findAllByHostId(UUID hostId);

    List<Meeting> findAllByWorkspaceIdAndScheduledAtBetween(UUID workspaceId, Instant from, Instant to);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Meeting m SET m.status = :newStatus, m.startedAt = :startedAt, m.updatedAt = :updatedAt " +
           "WHERE m.id = :id AND m.workspace.id = :workspaceId AND m.status = :expectedStatus")
    int updateStatusAtomically(
            @Param("id") UUID id,
            @Param("workspaceId") UUID workspaceId,
            @Param("expectedStatus") MeetingStatus expectedStatus,
            @Param("newStatus") MeetingStatus newStatus,
            @Param("startedAt") Instant startedAt,
            @Param("updatedAt") Instant updatedAt
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Meeting m SET m.status = com.k955.subnet.enums.Meeting.MeetingStatus.ENDED, " +
           "m.endedAt = :endedAt, m.updatedAt = :updatedAt " +
           "WHERE m.id = :id AND m.status = com.k955.subnet.enums.Meeting.MeetingStatus.LIVE")
    int endMeetingIfLive(
            @Param("id") UUID id,
            @Param("endedAt") Instant endedAt,
            @Param("updatedAt") Instant updatedAt
    );
}
