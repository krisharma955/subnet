package com.k955.subnet.service.impl;

import com.k955.subnet.dtos.Message.MemberMentionSuggestionResponse;
import com.k955.subnet.dtos.Message.MessageResponse;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.MessageMapper;
import com.k955.subnet.repository.ChannelMemberRepository;
import com.k955.subnet.repository.MessageMentionRepository;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.MessageMentionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class MessageMentionServiceImpl implements MessageMentionService {

    private static final Pattern USERNAME_QUERY = Pattern.compile("[a-zA-Z0-9]+");

    private final ChannelMemberRepository channelMemberRepository;
    private final MessageMentionRepository messageMentionRepository;
    private final MessageMapper messageMapper;
    private final JwtAuthUtil jwtAuthUtil;

    @Override
    @Transactional(readOnly = true)
    public List<MemberMentionSuggestionResponse> searchChannelMembers(UUID channelId, String query) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        if (!channelMemberRepository.existsByChannelIdAndUserId(channelId, userId)) {
            throw new BadRequestException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Only Channel Members can search mentions.");
        }

        if (query == null || query.isBlank() || !USERNAME_QUERY.matcher(query.trim()).matches()) {
            return List.of();
        }

        return channelMemberRepository.searchMemberProfilesByUsername(
                        channelId,
                        query.trim(),
                        PageRequest.of(0, 10)
                ).stream()
                .map(profile -> new MemberMentionSuggestionResponse(
                        profile.getUser().getId(),
                        profile.getUsername(),
                        profile.getUser().getName(),
                        profile.getAvatarKey(),
                        profile.getAvatarSeed()
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MessageResponse> getMyMentions(UUID channelId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        if (channelId != null && !channelMemberRepository.existsByChannelIdAndUserId(channelId, userId)) {
            throw new ResourceNotFoundException(ErrorCode.CHANNEL_NOT_FOUND, "Channel not found.");
        }
        return messageMentionRepository.findVisibleMentions(userId, channelId, pageable)
                .map(mention -> messageMapper.toMessageResponse(mention.getMessage()));
    }
}
