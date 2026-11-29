package com.k955.subnet.service.impl;

import com.k955.subnet.dtos.PollVote.PollVoteRequest;
import com.k955.subnet.dtos.PollVote.PollVoteResponse;
import com.k955.subnet.entity.Poll;
import com.k955.subnet.entity.PollOption;
import com.k955.subnet.entity.PollVote;
import com.k955.subnet.entity.User;
import com.k955.subnet.enums.Poll.Status;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.PollVoteMapper;
import com.k955.subnet.repository.*;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.PollVoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PollVoteServiceImpl implements PollVoteService {

    private final PollVoteRepository pollVoteRepository;
    private final PollRepository pollRepository;
    private final ChannelRepository channelRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final JwtAuthUtil jwtAuthUtil;
    private final UserRepository userRepository;
    private final PollOptionRepository pollOptionRepository;
    private final PollVoteMapper pollVoteMapper;

    @Override
    @Transactional
    public PollVoteResponse castVote(UUID channelId, UUID pollId, PollVoteRequest pollVoteRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new BadRequestException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Channel Membership was not found.");
        }

        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.POLL_NOT_FOUND, "The Poll Details can't be loaded at the moment. Try Later!"
                ));

        if (poll.getStatus() != Status.ACTIVE) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "This poll is already closed."
            );
        }

        if (!Instant.now().isBefore(poll.getExpiresAt())) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "This poll has expired."
            );
        }

        if (!poll.getMultipleChoice() && pollVoteRequest.optionIds().size() != 1) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "You can select only one option for this poll."
            );
        }

        if (new HashSet<>(pollVoteRequest.optionIds()).size() != pollVoteRequest.optionIds().size()) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "Duplicate poll options are not allowed."
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "Your User Details can't be loaded at the moment. Try Later!"
                ));

        if(!poll.getChannel().getId().equals(channelId)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "The Poll doesn't belong to this Channel.");
        }

        List<PollOption> options = new ArrayList<>();

        for(UUID optionId : pollVoteRequest.optionIds()) {
            PollOption pollOption = pollOptionRepository.findByIdAndPollId(optionId, pollId)
                    .orElseThrow(() -> new BadRequestException(
                            ErrorCode.BAD_REQUEST, "The selected option does not belong to this poll."
                    ));
            options.add(pollOption);
        }

        List<PollVote> existingVotes = pollVoteRepository.findAllByUserIdAndPollOptionPollId(userId, pollId);

        pollVoteRepository.deleteAll(existingVotes);

        List<PollVote> newVotes = options.stream()
                .map(option -> PollVote.builder()
                        .pollOption(option)
                        .user(user)
                        .build())
                .toList();

        pollVoteRepository.saveAll(newVotes);

        return pollVoteMapper.toPollVoteResponse(pollId, newVotes);
    }

    @Override
    @Transactional
    public void removeVote(UUID channelId, UUID pollId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new BadRequestException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Channel Membership was not found.");
        }

        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.POLL_NOT_FOUND, "The Poll Details can't be loaded at the moment. Try Later!"
                ));

        if (poll.getStatus() != Status.ACTIVE) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "This poll is already closed."
            );
        }

        if (!Instant.now().isBefore(poll.getExpiresAt())) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "This poll has expired."
            );
        }

        if(!poll.getChannel().getId().equals(channelId)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "The Poll doesn't belong to this Channel.");
        }

        List<PollVote> votes = pollVoteRepository.findAllByUserIdAndPollOptionPollId(userId, pollId);

        if (votes.isEmpty()) {
            throw new ResourceNotFoundException(ErrorCode.POLL_VOTE_NOT_FOUND, "You have not voted in this Poll."
            );
        }

        pollVoteRepository.deleteAll(votes);
    }

    @Override
    @Transactional(readOnly = true)
    public PollVoteResponse getYourVotes(UUID channelId, UUID pollId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean isChannelMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(!isChannelMember) {
            throw new BadRequestException(ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Channel Membership was not found.");
        }

        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.POLL_NOT_FOUND, "Poll not found."
                ));

        if (!poll.getChannel().getId().equals(channelId)) {
            throw new BadRequestException(
                    ErrorCode.BAD_REQUEST, "The Poll doesn't belong to this Channel."
            );
        }

        List<PollVote> votes = pollVoteRepository.findAllByUserIdAndPollOptionPollId(userId, pollId);

        if (votes.isEmpty()) {
            throw new ResourceNotFoundException(ErrorCode.POLL_VOTE_NOT_FOUND, "You have not voted in this Poll."
            );
        }

        return pollVoteMapper.toPollVoteResponse(pollId, votes);
    }

}
