package com.k955.subnet.service;

import com.k955.subnet.dtos.Message.MessageRequest;
import com.k955.subnet.dtos.Message.MessageResponse;
import com.k955.subnet.dtos.Message.UpdateMessageRequest;
import com.k955.subnet.dtos.MessageReaction.MessageReactionRequest;
import com.k955.subnet.dtos.MessageReaction.MessageReactionResponse;
import jakarta.validation.Valid;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface MessageService {

    MessageResponse sendMessage(UUID channelId, @Valid MessageRequest messageRequest);

    MessageResponse sendMessageFromWebSocket(UUID channelId, @Valid MessageRequest messageRequest, String userEmail);

    Page<MessageResponse> getChannelMessages(UUID channelId, Pageable pageable);

    MessageResponse getMessageById(UUID messageId);

    MessageResponse updateMessageById(UUID messageId, UpdateMessageRequest updateMessageRequest);

    MessageResponse updateMessageFromWebSocket(UUID channelId, UUID messageId, UpdateMessageRequest request, String userEmail);

    void deleteMessageById(UUID messageId);

    void deleteMessageFromWebSocket(UUID channelId, UUID messageId, String userEmail);

    MessageResponse replyToMessage(UUID messageId, @Valid MessageRequest messageRequest);

    MessageResponse replyToMessageFromWebSocket(
            UUID channelId, UUID messageId, @Valid MessageRequest messageRequest, String userEmail
    );

    Page<MessageResponse> getReplies(UUID messageId, Pageable pageable);

    MessageReactionResponse addMessageReaction(UUID messageId, @Valid MessageReactionRequest messageReactionRequest);

    MessageReactionResponse addMessageReactionFromWebSocket(UUID channelId, UUID messageId, MessageReactionRequest request, String userEmail);

    void removeMessageReaction(UUID messageId);

    void removeMessageReactionFromWebSocket(UUID channelId, UUID messageId, String userEmail);

    List<MessageReactionResponse> getMessageReactions(UUID messageId);

    Page<MessageResponse> searchMessages(UUID channelId, String content, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);

}
