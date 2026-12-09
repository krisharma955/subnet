package com.k955.subnet.controller;

import com.k955.subnet.dtos.Board.BoardDocumentResponse;
import com.k955.subnet.dtos.Board.BoardVersionResponse;
import com.k955.subnet.dtos.Board.SaveBoardDocumentRequest;
import com.k955.subnet.service.BoardDocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/boards/{boardId}")
@RequiredArgsConstructor
public class BoardDocumentController {

    private final BoardDocumentService boardDocumentService;

    @GetMapping("/document")
    public ResponseEntity<BoardDocumentResponse> getDocument(
            @PathVariable UUID workspaceId,
            @PathVariable UUID boardId
    ) {
        return ResponseEntity.ok(boardDocumentService.getDocument(workspaceId, boardId));
    }

    @PutMapping("/document")
    public ResponseEntity<BoardDocumentResponse> saveDocument(
            @PathVariable UUID workspaceId,
            @PathVariable UUID boardId,
            @Valid @RequestBody SaveBoardDocumentRequest request
    ) {
        return ResponseEntity.ok(boardDocumentService.saveDocument(workspaceId, boardId, request));
    }

    @GetMapping("/versions")
    public ResponseEntity<Page<BoardVersionResponse>> listVersions(
            @PathVariable UUID workspaceId,
            @PathVariable UUID boardId,
            @PageableDefault(size = 20, sort = "revision", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(boardDocumentService.listVersions(workspaceId, boardId, pageable));
    }

    @GetMapping("/versions/{versionId}")
    public ResponseEntity<BoardVersionResponse> getVersion(
            @PathVariable UUID workspaceId,
            @PathVariable UUID boardId,
            @PathVariable UUID versionId
    ) {
        return ResponseEntity.ok(boardDocumentService.getVersion(workspaceId, boardId, versionId));
    }

    @PostMapping("/versions")
    public ResponseEntity<BoardVersionResponse> createVersion(
            @PathVariable UUID workspaceId,
            @PathVariable UUID boardId
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(boardDocumentService.createVersion(workspaceId, boardId));
    }

    @PostMapping("/versions/{versionId}/restore")
    public ResponseEntity<BoardDocumentResponse> restoreVersion(
            @PathVariable UUID workspaceId,
            @PathVariable UUID boardId,
            @PathVariable UUID versionId
    ) {
        return ResponseEntity.ok(boardDocumentService.restoreVersion(workspaceId, boardId, versionId));
    }
}
