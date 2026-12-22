package com.k955.subnet.service;

import com.k955.subnet.dtos.PinnedMessage.PinnedMessageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PinnedMessageService {

    PinnedMessageResponse pinMessage(UUID channelId, UUID messageId);

    PinnedMessageResponse pinMessageFromWebSocket(UUID channelId, UUID messageId, String userEmail);

    void unpinMessage(UUID channelId, UUID messageId);

    void unpinMessageFromWebSocket(UUID channelId, UUID messageId, String userEmail);

    Page<PinnedMessageResponse> getPinnedMessages(UUID channelId, Pageable pageable);

    PinnedMessageResponse getPinnedMessageById(UUID channelId, UUID messageId);

}
