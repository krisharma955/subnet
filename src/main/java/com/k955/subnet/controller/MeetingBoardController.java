package com.k955.subnet.controller;

import com.k955.subnet.dtos.Board.AttachBoardRequest;
import com.k955.subnet.dtos.Board.BoardResponse;
import com.k955.subnet.service.WorkspaceBoardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/meetings/{meetingId}/boards")
@RequiredArgsConstructor
public class MeetingBoardController {

    private final WorkspaceBoardService workspaceBoardService;

    @PostMapping
    public ResponseEntity<BoardResponse> attachBoard(
            @PathVariable UUID workspaceId,
            @PathVariable UUID meetingId,
            @Valid @RequestBody AttachBoardRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workspaceBoardService.attachBoardToMeeting(workspaceId, meetingId, request));
    }

    @GetMapping
    public ResponseEntity<List<BoardResponse>> listMeetingBoards(
            @PathVariable UUID workspaceId,
            @PathVariable UUID meetingId
    ) {
        return ResponseEntity.ok(workspaceBoardService.listMeetingBoards(workspaceId, meetingId));
    }

    @DeleteMapping("/{boardId}")
    public ResponseEntity<Void> detachBoard(
            @PathVariable UUID workspaceId,
            @PathVariable UUID meetingId,
            @PathVariable UUID boardId
    ) {
        workspaceBoardService.detachBoardFromMeeting(workspaceId, meetingId, boardId);
        return ResponseEntity.noContent().build();
    }
}
