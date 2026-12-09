package com.k955.subnet.service;

import com.k955.subnet.dtos.Board.BoardCollaborationEvent;

import java.security.Principal;
import java.util.UUID;

public interface BoardCollaborationService {

    void handleBoardUpdate(UUID boardId, BoardCollaborationEvent event, Principal principal, String sessionId);

    void handleCursorUpdate(UUID boardId, BoardCollaborationEvent event, Principal principal, String sessionId);

    void handleSelectionUpdate(UUID boardId, BoardCollaborationEvent event, Principal principal, String sessionId);
}
