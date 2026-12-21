package com.k955.subnet.repository;

import com.k955.subnet.entity.ChannelMember;
import com.k955.subnet.entity.UserProfile;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChannelMemberRepository extends JpaRepository<ChannelMember, UUID> {

    Optional<ChannelMember> findByChannelIdAndUserId(UUID channelId, UUID userId);

    boolean existsByChannelIdAndUserId(UUID channelId, UUID userId);

    void deleteAllByChannelId(UUID channelId);

    List<ChannelMember> findAllByChannelId(UUID channelId);

    List<ChannelMember> findAllByUserIdAndChannelIdIn(UUID userId, Collection<UUID> channelIds);

    @Query("""
            SELECT profile
            FROM ChannelMember member
            JOIN UserProfile profile ON profile.user.id = member.user.id
            WHERE member.channel.id = :channelId
              AND LOWER(profile.username) LIKE LOWER(CONCAT(:prefix, '%'))
            ORDER BY LOWER(profile.username), profile.user.id
            """)
    List<UserProfile> searchMemberProfilesByUsername(
            @Param("channelId") UUID channelId,
            @Param("prefix") String prefix,
            Pageable pageable
    );

}
