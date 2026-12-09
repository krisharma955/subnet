package com.k955.subnet.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.k955.subnet.Util.RolePolicy;
import com.k955.subnet.dtos.Board.BoardDocumentResponse;
import com.k955.subnet.dtos.Board.BoardVersionResponse;
import com.k955.subnet.dtos.Board.SaveBoardDocumentRequest;
import com.k955.subnet.entity.*;
import com.k955.subnet.exception.*;
import com.k955.subnet.mapper.BoardMapper;
import com.k955.subnet.repository.*;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.BoardDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BoardDocumentServiceImpl implements BoardDocumentService {

    private static final int MAX_DOCUMENT_BYTES = 2 * 1024 * 1024; // 2 MB

    private final WorkspaceBoardRepository workspaceBoardRepository;
    private final BoardDocumentRepository boardDocumentRepository;
    private final BoardVersionRepository boardVersionRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;
    private final JwtAuthUtil jwtAuthUtil;
    private final RolePolicy rolePolicy;
    private final BoardMapper boardMapper;

    @Override
    @Transactional(readOnly = true)
    public BoardDocumentResponse getDocument(UUID workspaceId, UUID boardId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        requireActiveMembership(workspaceId, userId);
        requireBoardInWorkspace(workspaceId, boardId);

        BoardDocument document = boardDocumentRepository.findByBoardId(boardId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOARD_NOT_FOUND, "Board document not found."
                ));

        return boardMapper.toBoardDocumentResponse(document);
    }

    @Override
    @Transactional
    public BoardDocumentResponse saveDocument(UUID workspaceId, UUID boardId, SaveBoardDocumentRequest request) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        return saveDocumentForUser(workspaceId, boardId, userId, request);
    }

    @Override
    @Transactional
    public BoardDocumentResponse saveDocumentForUser(
            UUID workspaceId,
            UUID boardId,
            UUID userId,
            SaveBoardDocumentRequest request
    ) {
        requireActiveMembership(workspaceId, userId);
        requireBoardInWorkspace(workspaceId, boardId);
        validateDocumentPayload(request.elements(), request.appState());

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, "User not found."));

        BoardDocument document = boardDocumentRepository.findByBoardIdForUpdate(boardId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOARD_NOT_FOUND, "Board document not found."
                ));

        if (!document.getRevision().equals(request.baseRevision())) {
            throw new ConflictException(
                    ErrorCode.BOARD_REVISION_CONFLICT,
                    "Stale board revision. Expected " + document.getRevision() + " but got " + request.baseRevision()
            );
        }

        document.setElements(request.elements());
        document.setAppState(request.appState());
        document.setRevision(document.getRevision() + 1);
        document.setUpdatedBy(user);

        BoardDocument saved = boardDocumentRepository.saveAndFlush(document);
        return boardMapper.toBoardDocumentResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BoardVersionResponse> listVersions(UUID workspaceId, UUID boardId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        requireActiveMembership(workspaceId, userId);
        requireBoardInWorkspace(workspaceId, boardId);

        return boardVersionRepository.findAllByBoardIdOrderByRevisionDesc(boardId, pageable)
                .map(boardMapper::toBoardVersionResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public BoardVersionResponse getVersion(UUID workspaceId, UUID boardId, UUID versionId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        requireActiveMembership(workspaceId, userId);
        requireBoardInWorkspace(workspaceId, boardId);

        BoardVersion version = boardVersionRepository.findByIdAndBoardId(versionId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOARD_VERSION_NOT_FOUND, "Board version not found."
                ));

        return boardMapper.toBoardVersionResponse(version);
    }

    @Override
    @Transactional
    public BoardVersionResponse createVersion(UUID workspaceId, UUID boardId) {
        User currentUser = jwtAuthUtil.getCurrentUser();
        requireActiveMembership(workspaceId, currentUser.getId());
        WorkspaceBoard board = requireBoardInWorkspace(workspaceId, boardId);

        BoardDocument document = boardDocumentRepository.findByBoardId(boardId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOARD_NOT_FOUND, "Board document not found."
                ));

        return boardVersionRepository.findByBoardIdAndRevision(boardId, document.getRevision())
                .map(boardMapper::toBoardVersionResponse)
                .orElseGet(() -> {
                    ObjectNode snapshot = JsonNodeFactory.instance.objectNode();
                    snapshot.set("elements", document.getElements());
                    snapshot.set("appState", document.getAppState());

                    BoardVersion version = BoardVersion.builder()
                            .board(board)
                            .revision(document.getRevision())
                            .documentSnapshot(snapshot)
                            .createdBy(currentUser)
                            .build();
                    return boardMapper.toBoardVersionResponse(boardVersionRepository.save(version));
                });
    }

    @Override
    @Transactional
    public BoardDocumentResponse restoreVersion(UUID workspaceId, UUID boardId, UUID versionId) {
        User currentUser = jwtAuthUtil.getCurrentUser();
        WorkspaceMember membership = requireActiveMembership(workspaceId, currentUser.getId());
        WorkspaceBoard board = requireBoardInWorkspace(workspaceId, boardId);

        boolean isCreator = board.getCreatedBy().getId().equals(currentUser.getId());
        if (!rolePolicy.canManageBoard(membership.getRole(), isCreator)) {
            throw new ForbiddenException(
                    ErrorCode.BOARD_ACCESS_DENIED,
                    "Only the board creator, workspace owner, or admin can restore a board version."
            );
        }

        BoardVersion version = boardVersionRepository.findByIdAndBoardId(versionId, boardId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOARD_VERSION_NOT_FOUND, "Board version not found."
                ));

        JsonNode snapshot = version.getDocumentSnapshot();
        JsonNode elements = snapshot != null && snapshot.has("elements")
                ? snapshot.get("elements")
                : JsonNodeFactory.instance.arrayNode();
        JsonNode appState = snapshot != null && snapshot.has("appState")
                ? snapshot.get("appState")
                : JsonNodeFactory.instance.objectNode();

        BoardDocument document = boardDocumentRepository.findByBoardIdForUpdate(boardId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOARD_NOT_FOUND, "Board document not found."
                ));

        document.setElements(elements);
        document.setAppState(appState);
        document.setRevision(document.getRevision() + 1);
        document.setUpdatedBy(currentUser);

        BoardDocument saved = boardDocumentRepository.saveAndFlush(document);
        return boardMapper.toBoardDocumentResponse(saved);
    }

    private WorkspaceMember requireActiveMembership(UUID workspaceId, UUID userId) {
        return workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ForbiddenException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND,
                        "Active workspace membership is required."
                ));
    }

    private WorkspaceBoard requireBoardInWorkspace(UUID workspaceId, UUID boardId) {
        return workspaceBoardRepository.findByIdAndWorkspaceId(boardId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOARD_NOT_FOUND, "Workspace board not found."
                ));
    }

    private void validateDocumentPayload(JsonNode elements, JsonNode appState) {
        if (elements == null || !elements.isArray() || appState == null || !appState.isObject()) {
            throw new BadRequestException(
                    ErrorCode.INVALID_BOARD_DOCUMENT,
                    "Board document must contain an 'elements' JSON array and an 'appState' JSON object."
            );
        }
        int totalBytes = elements.toString().getBytes(StandardCharsets.UTF_8).length
                + appState.toString().getBytes(StandardCharsets.UTF_8).length;
        if (totalBytes > MAX_DOCUMENT_BYTES) {
            throw new PayloadTooLargeException(
                    ErrorCode.BOARD_DOCUMENT_TOO_LARGE,
                    "Board document exceeds the maximum allowed size of 2 MB."
            );
        }
    }
}
