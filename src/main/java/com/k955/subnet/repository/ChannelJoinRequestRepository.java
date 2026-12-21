package com.k955.subnet.repository;

import com.k955.subnet.entity.ChannelJoinRequest;
import com.k955.subnet.enums.ChannelJoinRequest.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChannelJoinRequestRepository extends JpaRepository<ChannelJoinRequest, UUID> {

    Optional<ChannelJoinRequest> findFirstByChannelIdAndUserIdOrderByRequestedAtDesc(UUID channelId, UUID userId);

    boolean existsByChannelIdAndUserIdAndStatus(UUID channelId, UUID userId, Status status);

    List<ChannelJoinRequest> findAllByUserIdAndChannelIdInOrderByRequestedAtDesc(UUID userId, Collection<UUID> channelIds);

    Page<ChannelJoinRequest> findAllByChannelIdAndStatus(UUID channelId, Status status, Pageable pageable);

    @Query(value = """
            SELECT request
            FROM ChannelJoinRequest request
            JOIN FETCH request.channel channel
            WHERE channel.workspace.id = :workspaceId
              AND request.status = :status
            """, countQuery = """
            SELECT COUNT(request)
            FROM ChannelJoinRequest request
            JOIN request.channel channel
            WHERE channel.workspace.id = :workspaceId
              AND request.status = :status
            """)
    Page<ChannelJoinRequest> findAllByWorkspaceIdAndStatus(
            @Param("workspaceId") UUID workspaceId,
            @Param("status") Status status,
            Pageable pageable
    );

}
