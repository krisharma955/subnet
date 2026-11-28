package com.k955.subnet.controller;

import com.k955.subnet.dtos.PinnedMessage.PinnedMessageResponse;
import com.k955.subnet.service.PinnedMessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/channels")
@RequiredArgsConstructor
public class PinnedMessageController {

    private final PinnedMessageService pinnedMessageService;

    @PostMapping("/{channelId}/pins/{messageId}")
    public ResponseEntity<PinnedMessageResponse> pinMessage(
            @PathVariable UUID channelId, @PathVariable UUID messageId
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pinnedMessageService.pinMessage(channelId, messageId));
    }

    @DeleteMapping("/{channelId}/pins/{messageId}")
    public ResponseEntity<Void> unpinMessage(
            @PathVariable UUID channelId, @PathVariable UUID messageId
    ) {
        pinnedMessageService.unpinMessage(channelId, messageId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{channelId}/pins")
    public ResponseEntity<Page<PinnedMessageResponse>> getPinnedMessages(
            @PathVariable UUID channelId,
            @PageableDefault(size = 10, sort = "pinnedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(pinnedMessageService.getPinnedMessages(channelId, pageable));
    }

    @GetMapping("/{channelId}/pins/{messageId}")
    public ResponseEntity<PinnedMessageResponse> getPinnedMessageById(
            @PathVariable UUID channelId, @PathVariable UUID messageId
    ) {
        return ResponseEntity.ok(pinnedMessageService.getPinnedMessageById(channelId, messageId));
    }

}
