package com.k955.subnet.controller;

import com.k955.subnet.dtos.Channel.ChannelResponse;
import com.k955.subnet.dtos.Channel.ChannelAccessStateResponse;
import com.k955.subnet.dtos.Channel.ChannelDiscoveryResponse;
import com.k955.subnet.dtos.Channel.CreateChannelRequest;
import com.k955.subnet.dtos.Channel.UpdateChannelRequest;
import com.k955.subnet.service.ChannelService;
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
@RequiredArgsConstructor
@RequestMapping("/api/workspaces")
public class ChannelController {

    private final ChannelService channelService;

    @PostMapping("/{workspaceId}/channels")
    public ResponseEntity<ChannelResponse> createChannel(
            @PathVariable UUID workspaceId, @Valid @RequestBody CreateChannelRequest createChannelRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(channelService.createChannel(workspaceId, createChannelRequest));
    }

    @GetMapping("/channels/{channelId}")
    public ResponseEntity<ChannelResponse> getChannelById(@PathVariable UUID channelId) {
        return ResponseEntity.ok(channelService.getChannelById(channelId));
    }

    @PatchMapping("/channels/{channelId}")
    public ResponseEntity<ChannelResponse> updateChannel(
            @PathVariable UUID channelId, @Valid @RequestBody UpdateChannelRequest updateChannelRequest
    ) {
        return ResponseEntity.ok(channelService.updateChannel(channelId, updateChannelRequest));
    }

    @DeleteMapping("/channels/{channelId}")
    public ResponseEntity<Void> deleteChannel(@PathVariable UUID channelId) {
        channelService.deleteChannel(channelId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{workspaceId}/channels")
    public ResponseEntity<Page<ChannelResponse>> getDiscoverableChannels(
            @PathVariable UUID workspaceId,
            @PageableDefault(size = 10, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(channelService.getDiscoverableChannels(workspaceId, pageable));
    }

    @GetMapping("/{workspaceId}/channels/discovery")
    public ResponseEntity<Page<ChannelDiscoveryResponse>> getChannelDiscovery(
            @PathVariable UUID workspaceId,
            @PageableDefault(size = 20, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(channelService.getChannelDiscovery(workspaceId, pageable));
    }

    @GetMapping("/channels/{channelId}/access-state")
    public ResponseEntity<ChannelAccessStateResponse> getChannelAccessState(@PathVariable UUID channelId) {
        return ResponseEntity.ok(channelService.getChannelAccessState(channelId));
    }

    @DeleteMapping("/channels/{channelId}/leave")
    public ResponseEntity<Void> leaveChannel(@PathVariable UUID channelId) {
        channelService.leaveChannel(channelId);
        return ResponseEntity.noContent().build();
    }

}
