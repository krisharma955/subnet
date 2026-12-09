package com.k955.subnet.service;

import java.util.Set;
import java.util.UUID;

public interface BoardPresenceService {

    void recordActivity(UUID boardId, UUID userId, String sessionId, UUID meetingId);

    Set<UUID> removeSession(String sessionId);

    void clearUserPresenceInBoard(UUID boardId, UUID userId);

    Set<UUID> getActiveUsers(UUID boardId);
}
