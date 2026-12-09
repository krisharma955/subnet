package com.k955.subnet.service.impl;

import com.k955.subnet.config.LiveKitConfig;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ExternalServiceException;
import com.k955.subnet.service.LiveKitService;
import io.livekit.server.*;
import livekit.LivekitModels;
import livekit.LivekitWebhook;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import retrofit2.Response;

import java.io.IOException;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LiveKitServiceImpl implements LiveKitService {

    private final LiveKitConfig liveKitConfig;
    private final RoomServiceClient roomServiceClient;
    private final WebhookReceiver webhookReceiver;

    @Override
    public String createRoom(String roomName) {
        ensureCredentialsConfigured(ErrorCode.LIVEKIT_ROOM_CREATION_FAILED);
        try {
            Response<LivekitModels.Room> response = roomServiceClient.createRoom(roomName).execute();
            if (!response.isSuccessful() || response.body() == null) {
                log.error("LiveKit createRoom failed for room={}, status={}", roomName, response.code());
                throw new ExternalServiceException(
                        ErrorCode.LIVEKIT_ROOM_CREATION_FAILED,
                        "Failed to provision LiveKit meeting room."
                );
            }
            return response.body().getName();
        } catch (IOException ex) {
            log.error("LiveKit createRoom I/O error for room={}", roomName, ex);
            throw new ExternalServiceException(
                    ErrorCode.LIVEKIT_ROOM_CREATION_FAILED,
                    "Failed to communicate with LiveKit while creating room."
            );
        }
    }

    @Override
    public String generateAccessToken(String roomName, UUID userId, String participantName, boolean canPublish) {
        ensureCredentialsConfigured(ErrorCode.LIVEKIT_TOKEN_GENERATION_FAILED);
        try {
            AccessToken token = new AccessToken(liveKitConfig.getApiKey(), liveKitConfig.getApiSecret());
            token.setIdentity(userId.toString());
            token.setName(participantName != null ? participantName : userId.toString());
            token.setExpiration(Date.from(Instant.now().plusSeconds(liveKitConfig.getTokenTtl())));
            token.addGrants(
                    new RoomJoin(true),
                    new RoomName(roomName),
                    new CanPublish(canPublish),
                    new CanSubscribe(true),
                    new CanPublishData(true)
            );
            return token.toJwt();
        } catch (RuntimeException ex) {
            log.error("Failed to generate LiveKit access token for room={}, userId={}", roomName, userId, ex);
            throw new ExternalServiceException(
                    ErrorCode.LIVEKIT_TOKEN_GENERATION_FAILED,
                    "Failed to generate LiveKit access token."
            );
        }
    }

    @Override
    public void removeParticipant(String roomName, String identity) {
        ensureCredentialsConfigured(ErrorCode.LIVEKIT_OPERATION_FAILED);
        try {
            Response<Void> response = roomServiceClient.removeParticipant(roomName, identity).execute();
            if (!response.isSuccessful() && response.code() != 404) {
                log.warn("LiveKit removeParticipant returned status={} for room={}, identity={}",
                        response.code(), roomName, identity);
            }
        } catch (IOException ex) {
            log.error("LiveKit removeParticipant I/O error for room={}, identity={}", roomName, identity, ex);
            throw new ExternalServiceException(
                    ErrorCode.LIVEKIT_OPERATION_FAILED,
                    "Failed to remove participant from LiveKit room."
            );
        }
    }

    @Override
    public void endRoom(String roomName) {
        ensureCredentialsConfigured(ErrorCode.LIVEKIT_OPERATION_FAILED);
        try {
            Response<Void> response = roomServiceClient.deleteRoom(roomName).execute();
            if (!response.isSuccessful() && response.code() != 404) {
                log.error("LiveKit deleteRoom failed for room={}, status={}", roomName, response.code());
                throw new ExternalServiceException(
                        ErrorCode.LIVEKIT_OPERATION_FAILED,
                        "Failed to terminate LiveKit room."
                );
            }
        } catch (IOException ex) {
            log.error("LiveKit deleteRoom I/O error for room={}", roomName, ex);
            throw new ExternalServiceException(
                    ErrorCode.LIVEKIT_OPERATION_FAILED,
                    "Failed to terminate LiveKit room."
            );
        }
    }

    @Override
    public LivekitWebhook.WebhookEvent verifyAndParseWebhook(String body, String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            throw new BadRequestException(ErrorCode.LIVEKIT_WEBHOOK_INVALID, "Missing webhook Authorization header.");
        }
        try {
            return webhookReceiver.receive(body, authorizationHeader);
        } catch (Exception ex) {
            log.warn("Invalid LiveKit webhook signature: {}", ex.getMessage());
            throw new BadRequestException(ErrorCode.LIVEKIT_WEBHOOK_INVALID, "Invalid LiveKit webhook signature.");
        }
    }

    @Override
    public String getLivekitUrl() {
        return liveKitConfig.getUrl();
    }

    @Override
    public long getTokenTtlSeconds() {
        return liveKitConfig.getTokenTtl();
    }

    private void ensureCredentialsConfigured(ErrorCode errorCode) {
        if (liveKitConfig.getApiKey() == null || liveKitConfig.getApiKey().isBlank()
                || liveKitConfig.getApiSecret() == null || liveKitConfig.getApiSecret().isBlank()) {
            throw new ExternalServiceException(errorCode, "LiveKit credentials are not configured.");
        }
    }
}
