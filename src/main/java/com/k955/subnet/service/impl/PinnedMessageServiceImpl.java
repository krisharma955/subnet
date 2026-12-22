package com.k955.subnet.service.impl;

import com.k955.subnet.Util.RolePolicy;
import com.k955.subnet.dtos.PinnedMessage.PinnedMessageResponse;
import com.k955.subnet.dtos.Message.ChatMessageEvent;
import com.k955.subnet.entity.*;
import com.k955.subnet.enums.ChannelMember.Role;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ForbiddenException;
import com.k955.subnet.exception.ConflictException;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.PinnedMessageMapper;
import com.k955.subnet.repository.*;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.PinnedMessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PinnedMessageServiceImpl implements PinnedMessageService {

    private final PinnedMessageRepository pinnedMessageRepository;
    private final PinnedMessageMapper pinnedMessageMapper;
    private final ChannelRepository channelRepository;
    private final MessageRepository messageRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final JwtAuthUtil jwtAuthUtil;
    private final UserRepository userRepository;
    private final RolePolicy rolePolicy;
    private final ChatEventPublisher chatEventPublisher;

    @Override
    @Transactional
    public PinnedMessageResponse pinMessage(UUID channelId, UUID messageId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        return pinMessage(channelId, messageId, userId);
    }

    @Override
    @Transactional
    public PinnedMessageResponse pinMessageFromWebSocket(UUID channelId, UUID messageId, String userEmail) {
        UUID userId = userRepository.findByEmail(userEmail).orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found.")).getId();
        return pinMessage(channelId, messageId, userId);
    }

    private PinnedMessageResponse pinMessage(UUID channelId, UUID messageId, UUID userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "Your User Details can't be loaded at the moment. Try Later!"
                ));

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "You do not have access to this channel.");
        }

        boolean alreadyPinned = pinnedMessageRepository.existsByChannelIdAndMessageId(channelId, messageId);
        if(alreadyPinned) {
            throw new ConflictException(ErrorCode.ALREADY_PINNED, "This message is already pinned.");
        }

        ChannelMember channelMember = channelMemberRepository.findByChannelIdAndUserId(channelId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Channel Membership was not found."
                ));

        Role role = channelMember.getRole();
        if(!rolePolicy.canPinMessage(role)) {
            throw new ForbiddenException(ErrorCode.CHANNEL_ROLE_REQUIRED, "Only channel admins and moderators can pin messages.");
        }

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at the moment. Try Later!"
                ));

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MESSAGE_NOT_FOUND, "The message can't be loaded at the moment."
                ));

        if(!message.getChannel().getId().equals(channelId)) {
            throw new ResourceNotFoundException(ErrorCode.MESSAGE_NOT_FOUND, "Message not found.");
        }

        PinnedMessage pinnedMessage = PinnedMessage.builder()
                .channel(channel)
                .message(message)
                .pinnedBy(user)
                .build();
        PinnedMessage saved = pinnedMessageRepository.save(pinnedMessage);

        PinnedMessageResponse response = pinnedMessageMapper.toPinnedMessageResponse(saved);
        chatEventPublisher.publish(ChatMessageEvent.Type.MESSAGE_PINNED, channelId, messageId, userId, response);
        return response;
    }

    @Override
    @Transactional
    public void unpinMessage(UUID channelId, UUID messageId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        unpinMessage(channelId, messageId, userId);
    }

    @Override
    @Transactional
    public void unpinMessageFromWebSocket(UUID channelId, UUID messageId, String userEmail) {
        UUID userId = userRepository.findByEmail(userEmail).orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found.")).getId();
        unpinMessage(channelId, messageId, userId);
    }

    private void unpinMessage(UUID channelId, UUID messageId, UUID userId) {

        ChannelMember channelMember = channelMemberRepository.findByChannelIdAndUserId(channelId, userId)
                .orElseThrow(() -> new ForbiddenException(
                        ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "You do not have access to this channel."
                ));

        PinnedMessage pinnedMessage = pinnedMessageRepository.findByChannelIdAndMessageId(channelId, messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PINNED_MESSAGE_NOT_FOUND, "The Pinned Message can't be loaded at the moment. Try Later!"
                ));

        if (!pinnedMessage.getChannel().getId().equals(channelId) || !pinnedMessage.getMessage().getChannel().getId().equals(channelId)) {
            throw new ResourceNotFoundException(ErrorCode.PINNED_MESSAGE_NOT_FOUND, "Pinned message not found.");
        }

        boolean isPinner = pinnedMessage.getPinnedBy().getId().equals(userId);
        boolean canModeratePins = rolePolicy.canPinMessage(channelMember.getRole());
        if(!isPinner && !canModeratePins) {
            throw new ForbiddenException(ErrorCode.CHANNEL_ROLE_REQUIRED, "Only the user who pinned this message or a channel admin/moderator can unpin it.");
        }

        pinnedMessageRepository.delete(pinnedMessage);
        chatEventPublisher.publish(ChatMessageEvent.Type.MESSAGE_UNPINNED, channelId, messageId, userId, null);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PinnedMessageResponse> getPinnedMessages(UUID channelId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "You do not have access to this channel.");
        }

        return pinnedMessageRepository.findByChannelId(channelId, pageable)
                .map(pinnedMessageMapper::toPinnedMessageResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public PinnedMessageResponse getPinnedMessageById(UUID channelId, UUID messageId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new ForbiddenException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "You do not have access to this channel.");
        }

        PinnedMessage pinnedMessage = pinnedMessageRepository.findByChannelIdAndMessageId(channelId, messageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PINNED_MESSAGE_NOT_FOUND, "The Pinned Message can't be loaded at the moment. Try Later!"
                ));

        return pinnedMessageMapper.toPinnedMessageResponse(pinnedMessage);
    }

}
