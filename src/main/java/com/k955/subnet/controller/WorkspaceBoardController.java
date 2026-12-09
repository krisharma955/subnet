package com.k955.subnet.controller;

import com.k955.subnet.dtos.Board.BoardResponse;
import com.k955.subnet.dtos.Board.CreateBoardRequest;
import com.k955.subnet.dtos.Board.UpdateBoardRequest;
import com.k955.subnet.service.WorkspaceBoardService;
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
@RequestMapping("/api/workspaces/{workspaceId}/boards")
@RequiredArgsConstructor
public class WorkspaceBoardController {

    private final WorkspaceBoardService workspaceBoardService;

    @PostMapping
    public ResponseEntity<BoardResponse> createBoard(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody CreateBoardRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workspaceBoardService.createBoard(workspaceId, request));
    }

    @GetMapping
    public ResponseEntity<Page<BoardResponse>> listBoards(
            @PathVariable UUID workspaceId,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(workspaceBoardService.listBoards(workspaceId, search, pageable));
    }

    @GetMapping("/{boardId}")
    public ResponseEntity<BoardResponse> getBoard(
            @PathVariable UUID workspaceId,
            @PathVariable UUID boardId
    ) {
        return ResponseEntity.ok(workspaceBoardService.getBoard(workspaceId, boardId));
    }

    @PatchMapping("/{boardId}")
    public ResponseEntity<BoardResponse> updateBoard(
            @PathVariable UUID workspaceId,
            @PathVariable UUID boardId,
            @Valid @RequestBody UpdateBoardRequest request
    ) {
        return ResponseEntity.ok(workspaceBoardService.updateBoard(workspaceId, boardId, request));
    }

    @DeleteMapping("/{boardId}")
    public ResponseEntity<Void> deleteBoard(
            @PathVariable UUID workspaceId,
            @PathVariable UUID boardId
    ) {
        workspaceBoardService.deleteBoard(workspaceId, boardId);
        return ResponseEntity.noContent().build();
    }
}
