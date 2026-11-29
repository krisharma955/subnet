package com.k955.subnet.service;

import com.k955.subnet.dtos.PollVote.PollVoteRequest;
import com.k955.subnet.dtos.PollVote.PollVoteResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface PollVoteService {

    PollVoteResponse castVote(UUID channelId, UUID pollId, @Valid PollVoteRequest pollVoteRequest);

    void removeVote(UUID channelId, UUID pollId);

    PollVoteResponse getYourVotes(UUID channelId, UUID pollId);

}
