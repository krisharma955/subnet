package com.k955.subnet.repository;

import com.k955.subnet.entity.Channel;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ChannelRepository extends JpaRepository<Channel, UUID> {

    boolean existsByWorkspaceIdAndName(UUID workspaceId, @NotBlank String name);

    Page<Channel> findAllByWorkspaceId(UUID workspaceId, Pageable pageable);

    @Query("""
            select c from Channel c
            where c.workspace.id = :workspaceId
              and (
                    c.type = com.k955.subnet.enums.Channel.Type.PUBLIC
                    or exists (
                        select 1 from ChannelMember cm
                        where cm.channel.id = c.id and cm.user.id = :userId
                    )
              )
            """)
    Page<Channel> findDiscoverableByWorkspaceIdForUser(
            @Param("workspaceId") UUID workspaceId,
            @Param("userId") UUID userId,
            Pageable pageable
    );

}
