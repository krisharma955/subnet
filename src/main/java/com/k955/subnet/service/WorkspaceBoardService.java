package com.k955.subnet.service;

import com.k955.subnet.dtos.Board.AttachBoardRequest;
import com.k955.subnet.dtos.Board.BoardResponse;
import com.k955.subnet.dtos.Board.CreateBoardRequest;
import com.k955.subnet.dtos.Board.UpdateBoardRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface WorkspaceBoardService {

    BoardResponse createBoard(UUID workspaceId, CreateBoardRequest request);

    Page<BoardResponse> listBoards(UUID workspaceId, String search, Pageable pageable);

    BoardResponse getBoard(UUID workspaceId, UUID boardId);

    BoardResponse updateBoard(UUID workspaceId, UUID boardId, UpdateBoardRequest request);

    void deleteBoard(UUID workspaceId, UUID boardId);

    BoardResponse attachBoardToMeeting(UUID workspaceId, UUID meetingId, AttachBoardRequest request);

    List<BoardResponse> listMeetingBoards(UUID workspaceId, UUID meetingId);

    void detachBoardFromMeeting(UUID workspaceId, UUID meetingId, UUID boardId);
}
