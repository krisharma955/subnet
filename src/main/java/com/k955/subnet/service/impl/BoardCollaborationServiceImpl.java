package com.k955.subnet.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.k955.subnet.dtos.Board.BoardCollaborationEvent;
import com.k955.subnet.entity.BoardDocument;
import com.k955.subnet.entity.BoardVersion;
import com.k955.subnet.entity.User;
import com.k955.subnet.entity.WorkspaceBoard;
import com.k955.subnet.enums.Board.BoardEventType;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ForbiddenException;
import com.k955.subnet.exception.PayloadTooLargeException;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.repository.*;
import com.k955.subnet.service.BoardCollaborationService;
import com.k955.subnet.service.BoardPresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class BoardCollaborationServiceImpl implements BoardCollaborationService {

    private static final int MAX_PAYLOAD_BYTES = 2 * 1024 * 1024;
    private static final long CURSOR_RATE_LIMIT_MS = 30L;
    private static final long VERSION_CHECKPOINT_INTERVAL = 10L;

    private final WorkspaceBoardRepository workspaceBoardRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final BoardDocumentRepository boardDocumentRepository;
    private final BoardVersionRepository boardVersionRepository;
    private final UserRepository userRepository;
    private final BoardPresenceService boardPresenceService;
    private final SimpMessagingTemplate messagingTemplate;

    private final Map<String, Long> lastCursorBroadcastMs = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public void handleBoardUpdate(UUID boardId, BoardCollaborationEvent event, Principal principal, String sessionId) {
        User user = resolveAuthorizedUser(boardId, principal);
        WorkspaceBoard board = requireBoard(boardId);

        if (event == null || event.payload() == null || event.baseRevision() == null) {
            throw new BadRequestException(ErrorCode.INVALID_BOARD_DOCUMENT, "Missing baseRevision or payload.");
        }

        validatePayloadSize(event.payload());

        BoardEventType eventType = event.eventType() == BoardEventType.ELEMENTS_DELETED
                ? BoardEventType.ELEMENTS_DELETED
                : BoardEventType.ELEMENTS_CHANGED;

        BoardDocument document = boardDocumentRepository.findByBoardIdForUpdate(boardId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOARD_NOT_FOUND, "Board document not found."));

        if (!document.getRevision().equals(event.baseRevision())) {
            ObjectNode resyncPayload = JsonNodeFactory.instance.objectNode();
            resyncPayload.set("elements", document.getElements());
            resyncPayload.set("appState", document.getAppState());

            BoardCollaborationEvent resyncEvent = new BoardCollaborationEvent(
                    UUID.randomUUID(),
                    boardId,
                    BoardEventType.DOCUMENT_RESYNC_REQUIRED,
                    user.getId(),
                    event.clientId(),
                    document.getRevision(),
                    resyncPayload,
                    Instant.now()
            );
            messagingTemplate.convertAndSend("/topic/boards/" + boardId + "/events", resyncEvent);
            return;
        }

        JsonNode payload = event.payload();
        if (payload.has("elements") && payload.get("elements").isArray()) {
            document.setElements(payload.get("elements"));
        }
        if (payload.has("appState") && payload.get("appState").isObject()) {
            document.setAppState(payload.get("appState"));
        }

        long newRevision = document.getRevision() + 1;
        document.setRevision(newRevision);
        document.setUpdatedBy(user);
        boardDocumentRepository.saveAndFlush(document);

        if (newRevision % VERSION_CHECKPOINT_INTERVAL == 0) {
            createCheckpointVersionIfAbsent(board, document, user);
        }

        boardPresenceService.recordActivity(boardId, user.getId(), sessionId, null);

        BoardCollaborationEvent broadcast = new BoardCollaborationEvent(
                UUID.randomUUID(),
                boardId,
                eventType,
                user.getId(),
                event.clientId(),
                newRevision,
                payload,
                Instant.now()
        );
        messagingTemplate.convertAndSend("/topic/boards/" + boardId + "/events", broadcast);
    }

    @Override
    public void handleCursorUpdate(UUID boardId, BoardCollaborationEvent event, Principal principal, String sessionId) {
        User user = resolveAuthorizedUser(boardId, principal);
        if (event == null || event.payload() == null) {
            return;
        }
        validatePayloadSize(event.payload());

        String rateKey = boardId + ":" + user.getId();
        long nowMs = System.currentTimeMillis();
        Long lastMs = lastCursorBroadcastMs.get(rateKey);
        if (lastMs != null && (nowMs - lastMs) < CURSOR_RATE_LIMIT_MS) {
            return;
        }
        lastCursorBroadcastMs.put(rateKey, nowMs);

        boardPresenceService.recordActivity(boardId, user.getId(), sessionId, null);

        BoardCollaborationEvent broadcast = new BoardCollaborationEvent(
                UUID.randomUUID(),
                boardId,
                BoardEventType.CURSOR_MOVED,
                user.getId(),
                event.clientId(),
                event.baseRevision(),
                event.payload(),
                Instant.now()
        );
        messagingTemplate.convertAndSend("/topic/boards/" + boardId + "/presence", broadcast);
    }

    @Override
    public void handleSelectionUpdate(UUID boardId, BoardCollaborationEvent event, Principal principal, String sessionId) {
        User user = resolveAuthorizedUser(boardId, principal);
        if (event == null || event.payload() == null) {
            return;
        }
        validatePayloadSize(event.payload());

        boardPresenceService.recordActivity(boardId, user.getId(), sessionId, null);

        BoardCollaborationEvent broadcast = new BoardCollaborationEvent(
                UUID.randomUUID(),
                boardId,
                BoardEventType.SELECTION_CHANGED,
                user.getId(),
                event.clientId(),
                event.baseRevision(),
                event.payload(),
                Instant.now()
        );
        messagingTemplate.convertAndSend("/topic/boards/" + boardId + "/presence", broadcast);
    }

    private User resolveAuthorizedUser(UUID boardId, Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new ForbiddenException(ErrorCode.BOARD_ACCESS_DENIED, "Unauthenticated WebSocket user.");
        }
        User user = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found."));

        WorkspaceBoard board = requireBoard(boardId);
        boolean isMember = workspaceMemberRepository.existsByWorkspaceIdAndUserId(
                board.getWorkspace().getId(),
                user.getId()
        );
        if (!isMember) {
            throw new ForbiddenException(ErrorCode.BOARD_ACCESS_DENIED, "Active workspace membership is required.");
        }
        return user;
    }

    private WorkspaceBoard requireBoard(UUID boardId) {
        return workspaceBoardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOARD_NOT_FOUND, "Board not found."));
    }

    private void validatePayloadSize(JsonNode payload) {
        int bytes = payload.toString().getBytes(StandardCharsets.UTF_8).length;
        if (bytes > MAX_PAYLOAD_BYTES) {
            throw new PayloadTooLargeException(
                    ErrorCode.BOARD_DOCUMENT_TOO_LARGE,
                    "Board collaboration payload exceeds maximum allowed size."
            );
        }
    }

    private void createCheckpointVersionIfAbsent(WorkspaceBoard board, BoardDocument document, User user) {
        if (boardVersionRepository.findByBoardIdAndRevision(board.getId(), document.getRevision()).isPresent()) {
            return;
        }
        ObjectNode snapshot = JsonNodeFactory.instance.objectNode();
        snapshot.set("elements", document.getElements());
        snapshot.set("appState", document.getAppState());

        BoardVersion version = BoardVersion.builder()
                .board(board)
                .revision(document.getRevision())
                .documentSnapshot(snapshot)
                .createdBy(user)
                .build();
        boardVersionRepository.save(version);
    }
}
