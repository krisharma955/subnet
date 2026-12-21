package com.k955.subnet.repository;

import com.k955.subnet.entity.MessageMention;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface MessageMentionRepository extends JpaRepository<MessageMention, UUID> {

    void deleteAllByMessageId(UUID messageId);

    @Query(value = """
            SELECT mention
            FROM MessageMention mention
            JOIN FETCH mention.message message
            JOIN FETCH message.channel channel
            WHERE mention.mentionedUser.id = :userId
              AND EXISTS (
                  SELECT member.id
                  FROM ChannelMember member
                  WHERE member.channel.id = channel.id AND member.user.id = :userId
              )
              AND (:channelId IS NULL OR channel.id = :channelId)
            """, countQuery = """
            SELECT COUNT(mention)
            FROM MessageMention mention
            JOIN mention.message message
            JOIN message.channel channel
            WHERE mention.mentionedUser.id = :userId
              AND EXISTS (
                  SELECT member.id
                  FROM ChannelMember member
                  WHERE member.channel.id = channel.id AND member.user.id = :userId
              )
              AND (:channelId IS NULL OR channel.id = :channelId)
            """)
    Page<MessageMention> findVisibleMentions(
            @Param("userId") UUID userId,
            @Param("channelId") UUID channelId,
            Pageable pageable
    );

}
