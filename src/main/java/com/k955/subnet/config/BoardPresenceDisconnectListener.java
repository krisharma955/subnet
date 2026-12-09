package com.k955.subnet.config;

import com.k955.subnet.dtos.Board.BoardCollaborationEvent;
import com.k955.subnet.enums.Board.BoardEventType;
import com.k955.subnet.service.BoardPresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BoardPresenceDisconnectListener {

    private final BoardPresenceService boardPresenceService;
    private final SimpMessagingTemplate messagingTemplate;

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        Set<UUID> affectedBoards = boardPresenceService.removeSession(sessionId);
        for (UUID boardId : affectedBoards) {
            BoardCollaborationEvent leftEvent = new BoardCollaborationEvent(
                    UUID.randomUUID(),
                    boardId,
                    BoardEventType.PRESENCE_LEFT,
                    null,
                    sessionId,
                    null,
                    null,
                    Instant.now()
            );
            messagingTemplate.convertAndSend("/topic/boards/" + boardId + "/presence", leftEvent);
        }
    }
}
