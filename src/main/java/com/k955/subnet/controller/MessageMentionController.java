package com.k955.subnet.controller;

import com.k955.subnet.dtos.Message.MemberMentionSuggestionResponse;
import com.k955.subnet.dtos.Message.MessageResponse;
import com.k955.subnet.service.MessageMentionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class MessageMentionController {

    private final MessageMentionService messageMentionService;

    @GetMapping("/channels/{channelId}/members/mention-suggestions")
    public ResponseEntity<List<MemberMentionSuggestionResponse>> searchChannelMembers(
            @PathVariable UUID channelId,
            @RequestParam String q
    ) {
        return ResponseEntity.ok(messageMentionService.searchChannelMembers(channelId, q));
    }

    @GetMapping("/me/mentions")
    public ResponseEntity<Page<MessageResponse>> getMyMentions(
            @RequestParam(required = false) UUID channelId,
            @PageableDefault(size = 20, sort = "message.createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(messageMentionService.getMyMentions(channelId, pageable));
    }
}
