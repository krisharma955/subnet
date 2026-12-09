package com.k955.subnet.controller;

import com.k955.subnet.dtos.Board.BoardCollaborationEvent;
import com.k955.subnet.service.BoardCollaborationService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class BoardWebSocketController {

    private final BoardCollaborationService boardCollaborationService;

    @MessageMapping("/boards/{boardId}/update")
    public void handleBoardUpdate(
            @DestinationVariable UUID boardId,
            @Payload BoardCollaborationEvent event,
            Principal principal,
            @Header("simpSessionId") String sessionId
    ) {
        boardCollaborationService.handleBoardUpdate(boardId, event, principal, sessionId);
    }

    @MessageMapping("/boards/{boardId}/cursor")
    public void handleCursorUpdate(
            @DestinationVariable UUID boardId,
            @Payload BoardCollaborationEvent event,
            Principal principal,
            @Header("simpSessionId") String sessionId
    ) {
        boardCollaborationService.handleCursorUpdate(boardId, event, principal, sessionId);
    }

    @MessageMapping("/boards/{boardId}/selection")
    public void handleSelectionUpdate(
            @DestinationVariable UUID boardId,
            @Payload BoardCollaborationEvent event,
            Principal principal,
            @Header("simpSessionId") String sessionId
    ) {
        boardCollaborationService.handleSelectionUpdate(boardId, event, principal, sessionId);
    }
}
