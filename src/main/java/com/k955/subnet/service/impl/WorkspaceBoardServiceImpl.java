package com.k955.subnet.service.impl;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.k955.subnet.Util.RolePolicy;
import com.k955.subnet.dtos.Board.AttachBoardRequest;
import com.k955.subnet.dtos.Board.BoardResponse;
import com.k955.subnet.dtos.Board.CreateBoardRequest;
import com.k955.subnet.dtos.Board.UpdateBoardRequest;
import com.k955.subnet.entity.*;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import com.k955.subnet.exception.*;
import com.k955.subnet.mapper.BoardMapper;
import com.k955.subnet.repository.*;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.WorkspaceBoardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkspaceBoardServiceImpl implements WorkspaceBoardService {

    private final WorkspaceBoardRepository workspaceBoardRepository;
    private final BoardDocumentRepository boardDocumentRepository;
    private final MeetingRepository meetingRepository;
    private final MeetingBoardRepository meetingBoardRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final JwtAuthUtil jwtAuthUtil;
    private final RolePolicy rolePolicy;
    private final BoardMapper boardMapper;

    @Override
    @Transactional
    public BoardResponse createBoard(UUID workspaceId, CreateBoardRequest request) {
        User currentUser = jwtAuthUtil.getCurrentUser();
        requireActiveMembership(workspaceId, currentUser.getId());

        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_NOT_FOUND, "Workspace not found."
                ));

        WorkspaceBoard board = WorkspaceBoard.builder()
                .workspace(workspace)
                .createdBy(currentUser)
                .name(request.name().trim())
                .description(request.description())
                .build();
        WorkspaceBoard savedBoard = workspaceBoardRepository.save(board);

        BoardDocument document = BoardDocument.builder()
                .board(savedBoard)
                .elements(JsonNodeFactory.instance.arrayNode())
                .appState(JsonNodeFactory.instance.objectNode())
                .revision(0L)
                .updatedBy(currentUser)
                .build();
        boardDocumentRepository.save(document);

        return boardMapper.toBoardResponse(savedBoard, 0L);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BoardResponse> listBoards(UUID workspaceId, String search, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        requireActiveMembership(workspaceId, userId);

        Page<WorkspaceBoard> boards = (search != null && !search.isBlank())
                ? workspaceBoardRepository.findAllByWorkspaceIdAndNameContainingIgnoreCase(workspaceId, search.trim(), pageable)
                : workspaceBoardRepository.findAllByWorkspaceId(workspaceId, pageable);

        return boards.map(board -> boardMapper.toBoardResponse(board, getLatestRevision(board.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public BoardResponse getBoard(UUID workspaceId, UUID boardId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        requireActiveMembership(workspaceId, userId);

        WorkspaceBoard board = workspaceBoardRepository.findByIdAndWorkspaceIdWithDetails(boardId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOARD_NOT_FOUND, "Workspace board not found."
                ));

        return boardMapper.toBoardResponse(board, getLatestRevision(boardId));
    }

    @Override
    @Transactional
    public BoardResponse updateBoard(UUID workspaceId, UUID boardId, UpdateBoardRequest request) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        WorkspaceMember membership = requireActiveMembership(workspaceId, userId);

        WorkspaceBoard board = workspaceBoardRepository.findByIdAndWorkspaceIdWithDetails(boardId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOARD_NOT_FOUND, "Workspace board not found."
                ));

        boolean isCreator = board.getCreatedBy().getId().equals(userId);
        if (!rolePolicy.canManageBoard(membership.getRole(), isCreator)) {
            throw new ForbiddenException(
                    ErrorCode.BOARD_ACCESS_DENIED,
                    "Only the board creator, workspace owner, or admin can update board metadata."
            );
        }

        if (request.name() != null && !request.name().isBlank()) {
            board.setName(request.name().trim());
        }
        if (request.description() != null) {
            board.setDescription(request.description());
        }

        WorkspaceBoard saved = workspaceBoardRepository.save(board);
        return boardMapper.toBoardResponse(saved, getLatestRevision(boardId));
    }

    @Override
    @Transactional
    public void deleteBoard(UUID workspaceId, UUID boardId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        WorkspaceMember membership = requireActiveMembership(workspaceId, userId);

        if (!rolePolicy.canDeleteBoard(membership.getRole())) {
            throw new ForbiddenException(
                    ErrorCode.BOARD_ACCESS_DENIED,
                    "Only workspace owners and admins can delete boards."
            );
        }

        WorkspaceBoard board = workspaceBoardRepository.findByIdAndWorkspaceId(boardId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOARD_NOT_FOUND, "Workspace board not found."
                ));

        if (meetingBoardRepository.existsByBoardIdAndMeetingStatus(boardId, MeetingStatus.LIVE)) {
            throw new ConflictException(
                    ErrorCode.BOARD_ATTACHED_TO_ACTIVE_MEETING,
                    "Cannot delete a board attached to an active meeting."
            );
        }

        meetingBoardRepository.deleteAllByBoardId(boardId);
        workspaceBoardRepository.delete(board);
    }

    @Override
    @Transactional
    public BoardResponse attachBoardToMeeting(UUID workspaceId, UUID meetingId, AttachBoardRequest request) {
        User currentUser = jwtAuthUtil.getCurrentUser();
        WorkspaceMember membership = requireActiveMembership(workspaceId, currentUser.getId());

        if (!rolePolicy.canManageMeetings(membership.getRole())) {
            throw new ForbiddenException(
                    ErrorCode.MEETING_ACCESS_DENIED,
                    "Only workspace owners and admins can attach boards to meetings."
            );
        }

        Meeting meeting = meetingRepository.findByIdAndWorkspaceId(meetingId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MEETING_NOT_FOUND, "Meeting not found."
                ));

        if (meeting.getStatus() == MeetingStatus.CANCELLED) {
            throw new ConflictException(
                    ErrorCode.MEETING_ALREADY_CANCELLED,
                    "Cannot attach a board to a cancelled meeting."
            );
        }

        WorkspaceBoard board = workspaceBoardRepository.findByIdAndWorkspaceIdWithDetails(request.boardId(), workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.BOARD_NOT_FOUND, "Board not found in this workspace."
                ));

        if (meetingBoardRepository.existsByMeetingIdAndBoardId(meetingId, board.getId())) {
            throw new ConflictException(
                    ErrorCode.BOARD_ALREADY_ATTACHED,
                    "Board is already attached to this meeting."
            );
        }

        MeetingBoard association = MeetingBoard.builder()
                .id(new MeetingBoardId(meeting.getId(), board.getId()))
                .meeting(meeting)
                .board(board)
                .attachedBy(currentUser)
                .build();
        meetingBoardRepository.save(association);

        return boardMapper.toBoardResponse(board, getLatestRevision(board.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BoardResponse> listMeetingBoards(UUID workspaceId, UUID meetingId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        requireActiveMembership(workspaceId, userId);

        meetingRepository.findByIdAndWorkspaceId(meetingId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MEETING_NOT_FOUND, "Meeting not found."
                ));

        return meetingBoardRepository.findAllByMeetingIdWithBoard(meetingId)
                .stream()
                .map(mb -> boardMapper.toBoardResponse(mb.getBoard(), getLatestRevision(mb.getBoard().getId())))
                .toList();
    }

    @Override
    @Transactional
    public void detachBoardFromMeeting(UUID workspaceId, UUID meetingId, UUID boardId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        WorkspaceMember membership = requireActiveMembership(workspaceId, userId);

        if (!rolePolicy.canManageMeetings(membership.getRole())) {
            throw new ForbiddenException(
                    ErrorCode.MEETING_ACCESS_DENIED,
                    "Only workspace owners and admins can detach boards from meetings."
            );
        }

        meetingRepository.findByIdAndWorkspaceId(meetingId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.MEETING_NOT_FOUND, "Meeting not found."
                ));

        if (!meetingBoardRepository.existsByMeetingIdAndBoardId(meetingId, boardId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.BOARD_NOT_FOUND, "Board is not attached to this meeting."
            );
        }

        meetingBoardRepository.deleteByMeetingIdAndBoardId(meetingId, boardId);
    }

    private WorkspaceMember requireActiveMembership(UUID workspaceId, UUID userId) {
        return workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ForbiddenException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND,
                        "Active workspace membership is required."
                ));
    }

    private Long getLatestRevision(UUID boardId) {
        return boardDocumentRepository.findByBoardId(boardId)
                .map(BoardDocument::getRevision)
                .orElse(0L);
    }
}
