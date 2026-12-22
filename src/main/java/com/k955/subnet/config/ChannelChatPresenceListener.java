package com.k955.subnet.config;

import com.k955.subnet.dtos.Message.ChatMessageEvent;
import com.k955.subnet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class ChannelChatPresenceListener {

    private static final Pattern CHANNEL_TOPIC_PATTERN = Pattern.compile("^/topic/channels/([0-9a-fA-F-]{36})/messages$");
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final Map<UUID, Map<String, UUID>> sessionsByChannel = new ConcurrentHashMap<>();

    @EventListener
    public void onSubscribe(SessionSubscribeEvent event) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(event.getMessage(), StompHeaderAccessor.class);
        if (accessor == null || accessor.getUser() == null || accessor.getSessionId() == null) return;
        Matcher matcher = CHANNEL_TOPIC_PATTERN.matcher(accessor.getDestination() == null ? "" : accessor.getDestination());
        if (!matcher.matches()) return;
        UUID channelId = UUID.fromString(matcher.group(1));
        UUID userId = userRepository.findByEmail(accessor.getUser().getName()).map(user -> user.getId()).orElse(null);
        if (userId == null) return;
        Map<String, UUID> sessions = sessionsByChannel.computeIfAbsent(channelId, ignored -> new ConcurrentHashMap<>());
        boolean wasOffline = !sessions.containsValue(userId);
        sessions.put(accessor.getSessionId(), userId);
        if (wasOffline) publish(ChatMessageEvent.Type.PRESENCE_JOINED, channelId, userId);
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        sessionsByChannel.forEach((channelId, sessions) -> {
            UUID userId = sessions.remove(sessionId);
            if (userId != null && !sessions.containsValue(userId)) publish(ChatMessageEvent.Type.PRESENCE_LEFT, channelId, userId);
            if (sessions.isEmpty()) sessionsByChannel.remove(channelId, sessions);
        });
    }

    private void publish(ChatMessageEvent.Type type, UUID channelId, UUID userId) {
        messagingTemplate.convertAndSend("/topic/channels/" + channelId + "/messages",
                new ChatMessageEvent(UUID.randomUUID(), type, channelId, null, userId, Instant.now(), null));
    }
}
