package com.k955.subnet.controller;

import com.k955.subnet.service.LiveKitWebhookService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks/livekit")
@RequiredArgsConstructor
public class LiveKitWebhookController {

    private final LiveKitWebhookService liveKitWebhookService;

    @PostMapping
    public ResponseEntity<Void> handleWebhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader
    ) {
        liveKitWebhookService.processWebhook(rawBody, authorizationHeader);
        return ResponseEntity.ok().build();
    }
}
