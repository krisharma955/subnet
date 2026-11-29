package com.k955.subnet.controller;

import com.k955.subnet.dtos.Poll.PollRequest;
import com.k955.subnet.dtos.Poll.PollResponse;
import com.k955.subnet.dtos.Poll.UpdatePollRequest;
import com.k955.subnet.enums.Poll.Status;
import com.k955.subnet.service.PollService;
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
public class PollController {

    private final PollService pollService;

    @PostMapping("/{channelId}/polls")
    public ResponseEntity<PollResponse> createPoll(
            @PathVariable UUID channelId, @Valid @RequestBody PollRequest pollRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pollService.createPoll(channelId, pollRequest));
    }

    @GetMapping("/{channelId}/polls")
    public ResponseEntity<Page<PollResponse>> getChannelPolls(
            @PathVariable UUID channelId,
            @RequestParam(required = false) Status status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(pollService.getChannelPolls(channelId, status, pageable));
    }

    @GetMapping("/{channelId}/polls/{pollId}")
    public ResponseEntity<PollResponse> getPollById(@PathVariable UUID channelId, @PathVariable UUID pollId) {
        return ResponseEntity.ok(pollService.getPollById(channelId, pollId));
    }

    @PatchMapping("/{channelId}/polls/{pollId}")
    public ResponseEntity<PollResponse> updatePollById(
            @PathVariable UUID channelId, @PathVariable UUID pollId, @Valid @RequestBody UpdatePollRequest updatePollRequest
    ) {
        return ResponseEntity.ok(pollService.updatePollById(channelId, pollId, updatePollRequest));
    }

    @PatchMapping("/{channelId}/polls/{pollId}/close")
    public ResponseEntity<PollResponse> closePoll(@PathVariable UUID channelId, @PathVariable UUID pollId) {
        return ResponseEntity.ok(pollService.closePoll(channelId, pollId));
    }

    @DeleteMapping("/{channelId}/polls/{pollId}")
    public ResponseEntity<Void> deletePoll(@PathVariable UUID channelId, @PathVariable UUID pollId) {
        pollService.deletePoll(channelId, pollId);
        return ResponseEntity.noContent().build();
    }


}
