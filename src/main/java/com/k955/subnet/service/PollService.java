package com.k955.subnet.service;

import com.k955.subnet.dtos.Poll.PollRequest;
import com.k955.subnet.dtos.Poll.PollResponse;
import com.k955.subnet.dtos.Poll.UpdatePollRequest;
import com.k955.subnet.enums.Poll.Status;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PollService {

    PollResponse createPoll(UUID channelId, @Valid PollRequest pollRequest);

    Page<PollResponse> getChannelPolls(UUID channelId, Status status, Pageable pageable);

    PollResponse getPollById(UUID channelId, UUID pollId);

    PollResponse updatePollById(UUID channelId, UUID pollId, @Valid UpdatePollRequest updatePollRequest);

    PollResponse closePoll(UUID channelId, UUID pollId);

    void deletePoll(UUID channelId, UUID pollId);

}
