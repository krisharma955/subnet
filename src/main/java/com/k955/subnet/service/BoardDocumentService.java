package com.k955.subnet.service;

import com.k955.subnet.dtos.Board.BoardDocumentResponse;
import com.k955.subnet.dtos.Board.BoardVersionResponse;
import com.k955.subnet.dtos.Board.SaveBoardDocumentRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface BoardDocumentService {

    BoardDocumentResponse getDocument(UUID workspaceId, UUID boardId);

    BoardDocumentResponse saveDocument(UUID workspaceId, UUID boardId, SaveBoardDocumentRequest request);

    BoardDocumentResponse saveDocumentForUser(UUID workspaceId, UUID boardId, UUID userId, SaveBoardDocumentRequest request);

    Page<BoardVersionResponse> listVersions(UUID workspaceId, UUID boardId, Pageable pageable);

    BoardVersionResponse getVersion(UUID workspaceId, UUID boardId, UUID versionId);

    BoardVersionResponse createVersion(UUID workspaceId, UUID boardId);

    BoardDocumentResponse restoreVersion(UUID workspaceId, UUID boardId, UUID versionId);
}
