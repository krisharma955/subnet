package com.k955.subnet.repository;

import com.k955.subnet.dtos.PinnedMessage.PinnedMessageResponse;
import com.k955.subnet.entity.PinnedMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PinnedMessageRepository extends JpaRepository<PinnedMessage, UUID> {

    Optional<PinnedMessage> findByChannelIdAndMessageId(UUID channelId, UUID messageId);

    Page<PinnedMessage> findByChannelId(UUID channelId, Pageable pageable);

    boolean existsByChannelIdAndMessageId(UUID channelId, UUID messageId);

}
