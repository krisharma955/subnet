package com.k955.subnet.service.impl;

import com.k955.subnet.service.BoardPresenceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class BoardPresenceServiceImpl implements BoardPresenceService {

    private static final Duration PRESENCE_TTL = Duration.ofSeconds(90);
    private static final String PRESENCE_KEY_PREFIX = "board:presence:";
    private static final String SESSION_BOARDS_PREFIX = "board:session:";

    private final StringRedisTemplate redisTemplate;

    // Fallback in-memory presence store when Redis is unavailable
    private final Map<UUID, Map<String, PresenceEntry>> localBoardPresence = new ConcurrentHashMap<>();
    private final Map<String, Set<UUID>> localSessionBoards = new ConcurrentHashMap<>();

    public BoardPresenceServiceImpl(@Autowired(required = false) StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void recordActivity(UUID boardId, UUID userId, String sessionId, UUID meetingId) {
        if (boardId == null || userId == null || sessionId == null) {
            return;
        }
        String effectiveMeeting = meetingId != null ? meetingId.toString() : "";
        String value = userId + "|" + Instant.now().toEpochMilli() + "|" + effectiveMeeting;

        if (redisTemplate != null) {
            try {
                String presenceKey = PRESENCE_KEY_PREFIX + boardId + ":" + sessionId;
                String sessionKey = SESSION_BOARDS_PREFIX + sessionId;
                redisTemplate.opsForValue().set(presenceKey, value, PRESENCE_TTL);
                redisTemplate.opsForSet().add(sessionKey, boardId.toString());
                redisTemplate.expire(sessionKey, PRESENCE_TTL);
                return;
            } catch (Exception ex) {
                log.debug("Redis unavailable for presence recordActivity, using local fallback: {}", ex.getMessage());
            }
        }

        localBoardPresence
                .computeIfAbsent(boardId, k -> new ConcurrentHashMap<>())
                .put(sessionId, new PresenceEntry(userId, Instant.now().plus(PRESENCE_TTL)));
        localSessionBoards
                .computeIfAbsent(sessionId, k -> ConcurrentHashMap.newKeySet())
                .add(boardId);
    }

    @Override
    public Set<UUID> removeSession(String sessionId) {
        if (sessionId == null) {
            return Set.of();
        }

        Set<UUID> affectedBoards = new HashSet<>();

        if (redisTemplate != null) {
            try {
                String sessionKey = SESSION_BOARDS_PREFIX + sessionId;
                Set<String> boardIds = redisTemplate.opsForSet().members(sessionKey);
                if (boardIds != null) {
                    for (String boardIdStr : boardIds) {
                        UUID boardId = UUID.fromString(boardIdStr);
                        affectedBoards.add(boardId);
                        redisTemplate.delete(PRESENCE_KEY_PREFIX + boardId + ":" + sessionId);
                    }
                }
                redisTemplate.delete(sessionKey);
                return affectedBoards;
            } catch (Exception ex) {
                log.debug("Redis unavailable for presence removeSession, using local fallback: {}", ex.getMessage());
            }
        }

        Set<UUID> localBoards = localSessionBoards.remove(sessionId);
        if (localBoards != null) {
            for (UUID boardId : localBoards) {
                Map<String, PresenceEntry> sessions = localBoardPresence.get(boardId);
                if (sessions != null) {
                    sessions.remove(sessionId);
                }
                affectedBoards.add(boardId);
            }
        }
        return affectedBoards;
    }

    @Override
    public void clearUserPresenceInBoard(UUID boardId, UUID userId) {
        if (boardId == null || userId == null) {
            return;
        }
        if (redisTemplate != null) {
            try {
                Set<String> keys = redisTemplate.keys(PRESENCE_KEY_PREFIX + boardId + ":*");
                if (keys != null) {
                    for (String key : keys) {
                        String val = redisTemplate.opsForValue().get(key);
                        if (val != null && val.startsWith(userId.toString() + "|")) {
                            redisTemplate.delete(key);
                        }
                    }
                }
                return;
            } catch (Exception ex) {
                log.debug("Redis unavailable for clearUserPresenceInBoard, using local fallback: {}", ex.getMessage());
            }
        }

        Map<String, PresenceEntry> sessions = localBoardPresence.get(boardId);
        if (sessions != null) {
            sessions.entrySet().removeIf(e -> e.getValue().userId().equals(userId));
        }
    }

    @Override
    public Set<UUID> getActiveUsers(UUID boardId) {
        Set<UUID> users = new HashSet<>();
        if (redisTemplate != null) {
            try {
                Set<String> keys = redisTemplate.keys(PRESENCE_KEY_PREFIX + boardId + ":*");
                if (keys != null) {
                    for (String key : keys) {
                        String val = redisTemplate.opsForValue().get(key);
                        if (val != null) {
                            String[] parts = val.split("\\|", 2);
                            users.add(UUID.fromString(parts[0]));
                        }
                    }
                }
                return users;
            } catch (Exception ex) {
                log.debug("Redis unavailable for getActiveUsers, using local fallback: {}", ex.getMessage());
            }
        }

        Map<String, PresenceEntry> sessions = localBoardPresence.get(boardId);
        if (sessions != null) {
            Instant now = Instant.now();
            sessions.entrySet().removeIf(e -> e.getValue().expiresAt().isBefore(now));
            sessions.values().forEach(entry -> users.add(entry.userId()));
        }
        return users;
    }

    private record PresenceEntry(UUID userId, Instant expiresAt) {
    }
}
