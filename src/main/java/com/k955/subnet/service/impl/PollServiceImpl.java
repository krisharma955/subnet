package com.k955.subnet.service.impl;

import com.k955.subnet.dtos.Poll.PollOptionRequest;
import com.k955.subnet.dtos.Poll.PollRequest;
import com.k955.subnet.dtos.Poll.PollResponse;
import com.k955.subnet.dtos.Poll.UpdatePollRequest;
import com.k955.subnet.entity.Channel;
import com.k955.subnet.entity.Poll;
import com.k955.subnet.entity.PollOption;
import com.k955.subnet.entity.User;
import com.k955.subnet.enums.Poll.Status;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.PollMapper;
import com.k955.subnet.mapper.PollOptionMapper;
import com.k955.subnet.repository.ChannelMemberRepository;
import com.k955.subnet.repository.ChannelRepository;
import com.k955.subnet.repository.PollRepository;
import com.k955.subnet.repository.UserRepository;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.PollService;
import com.k955.subnet.specification.PollSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PollServiceImpl implements PollService {

    private final PollRepository pollRepository;
    private final ChannelRepository channelRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final JwtAuthUtil jwtAuthUtil;
    private final UserRepository userRepository;
    private final PollOptionMapper pollOptionMapper;
    private final PollMapper pollMapper;

    @Override
    @Transactional
    public PollResponse createPoll(UUID channelId, PollRequest pollRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new BadRequestException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Channel Membership was not found.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "Your User Details can't be loaded at the moment. Try Later!"
                ));

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at the moment. Try Later!"
                ));

        Poll poll = Poll.builder()
                .channel(channel)
                .createdBy(user)
                .question(pollRequest.question())
                .multipleChoice(Boolean.TRUE.equals(pollRequest.multipleChoice()))
                .anonymous(Boolean.TRUE.equals(pollRequest.anonymous()))
                .build();

        for(PollOptionRequest optionRequest : pollRequest.options()) {
            PollOption option = pollOptionMapper.toPollOption(optionRequest);
            option.setPoll(poll);
            poll.getOptions().add(option);
        }

        Poll saved = pollRepository.save(poll);

        return pollMapper.toPollResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PollResponse> getChannelPolls(UUID channelId, Status status, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new BadRequestException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Channel Membership was not found.");
        }

        return pollRepository
                .findAll(PollSpecification.filterBy(channelId, status), pageable)
                .map(pollMapper::toPollResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public PollResponse getPollById(UUID channelId, UUID pollId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new BadRequestException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Channel Membership was not found.");
        }

        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.POLL_NOT_FOUND, "The Poll Details can't be loaded at the moment. Try Later!"
                ));

        if (!poll.getChannel().getId().equals(channelId)) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "The Poll does not belong to this channel."
            );
        }

        return pollMapper.toPollResponse(poll);
    }

    @Override
    @Transactional
    public PollResponse updatePollById(UUID channelId, UUID pollId, UpdatePollRequest updatePollRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.POLL_NOT_FOUND, "The Poll Details can't be loaded at the moment. Try Later!"
                ));

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new BadRequestException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Channel Membership was not found.");
        }

        if(!poll.getChannel().getId().equals(channelId)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "The Poll Details can't be loaded at the moment. Try Later!");
        }

        if(!poll.getCreatedBy().getId().equals(userId)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "You cannot update Poll Details.");
        }

        if(poll.getStatus().equals(Status.CLOSED)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "The Poll has been closed and cannot be updated now.");
        }

        if(updatePollRequest.question() != null && !updatePollRequest.question().isBlank()) {
            poll.setQuestion(updatePollRequest.question());
        }

        Poll saved = pollRepository.save(poll);

        return pollMapper.toPollResponse(saved);
    }

    @Override
    @Transactional
    public PollResponse closePoll(UUID channelId, UUID pollId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.POLL_NOT_FOUND, "The Poll Details can't be loaded at the moment. Try Later!"
                ));

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new BadRequestException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Channel Membership was not found.");
        }

        if(!poll.getChannel().getId().equals(channelId)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "The Poll Details can't be loaded at the moment. Try Later!");
        }

        if(!poll.getCreatedBy().getId().equals(userId)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "You're not authorized to close this Poll.");
        }

        poll.setStatus(Status.CLOSED);

        Poll saved = pollRepository.save(poll);

        return pollMapper.toPollResponse(saved);
    }

    @Override
    @Transactional
    public void deletePoll(UUID channelId, UUID pollId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.POLL_NOT_FOUND, "The Poll Details can't be loaded at the moment. Try Later!"
                ));

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new BadRequestException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Channel Membership was not found.");
        }

        if(!poll.getChannel().getId().equals(channelId)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "The Poll Details can't be loaded at the moment. Try Later!");
        }

        if(!poll.getCreatedBy().getId().equals(userId)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "You're not authorized to delete this Poll.");
        }

        pollRepository.delete(poll);
    }

}
