package com.k955.subnet.service;

import livekit.LivekitWebhook;

import java.util.UUID;

public interface LiveKitService {

    String createRoom(String roomName);

    String generateAccessToken(String roomName, UUID userId, String participantName, boolean canPublish);

    void removeParticipant(String roomName, String identity);

    void endRoom(String roomName);

    LivekitWebhook.WebhookEvent verifyAndParseWebhook(String body, String authorizationHeader);

    String getLivekitUrl();

    long getTokenTtlSeconds();
}
