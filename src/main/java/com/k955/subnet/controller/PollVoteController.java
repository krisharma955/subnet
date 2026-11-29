package com.k955.subnet.controller;

import com.k955.subnet.dtos.PollVote.PollVoteRequest;
import com.k955.subnet.dtos.PollVote.PollVoteResponse;
import com.k955.subnet.service.PollVoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/channels")
@RequiredArgsConstructor
public class PollVoteController {

    private final PollVoteService pollVoteService;

    @PostMapping("/{channelId}/polls/{pollId}/votes")
    public ResponseEntity<PollVoteResponse> castVote(
            @PathVariable UUID channelId,
            @PathVariable UUID pollId,
            @Valid @RequestBody PollVoteRequest pollVoteRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pollVoteService.castVote(channelId, pollId, pollVoteRequest));
    }

    @DeleteMapping("/{channelId}/polls/{pollId}/votes")
    public ResponseEntity<Void> removeVote(
            @PathVariable UUID channelId, @PathVariable UUID pollId
    ) {
        pollVoteService.removeVote(channelId, pollId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{channelId}/polls/{pollId}/votes/me")
    public ResponseEntity<PollVoteResponse> getYourVotes(
            @PathVariable UUID channelId, @PathVariable UUID pollId
    ) {
        return ResponseEntity.ok(pollVoteService.getYourVotes(channelId, pollId));
    }

}
