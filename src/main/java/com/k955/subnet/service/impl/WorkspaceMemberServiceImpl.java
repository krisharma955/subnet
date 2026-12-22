package com.k955.subnet.service.impl;

import com.k955.subnet.Util.RolePolicy;
import com.k955.subnet.dtos.Workspace.WorkspaceMemberResponse;
import com.k955.subnet.entity.MeetingParticipant;
import com.k955.subnet.entity.WorkspaceBoard;
import com.k955.subnet.entity.WorkspaceMember;
import com.k955.subnet.enums.Meeting.MeetingStatus;
import com.k955.subnet.enums.WorkspaceMember.Role;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ForbiddenException;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.WorkspaceMemberMapper;
import com.k955.subnet.repository.MeetingParticipantRepository;
import com.k955.subnet.repository.UserRepository;
import com.k955.subnet.repository.WorkspaceBoardRepository;
import com.k955.subnet.repository.WorkspaceMemberRepository;
import com.k955.subnet.repository.WorkspaceRepository;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.BoardPresenceService;
import com.k955.subnet.service.LiveKitService;
import com.k955.subnet.service.WorkspaceMemberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceMemberServiceImpl implements WorkspaceMemberService {

    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;
    private final WorkspaceBoardRepository workspaceBoardRepository;
    private final LiveKitService liveKitService;
    private final BoardPresenceService boardPresenceService;
    private final JwtAuthUtil jwtAuthUtil;
    private final WorkspaceMemberMapper workspaceMemberMapper;
    private final RolePolicy rolePolicy;

    @Override
    @Transactional
    public Page<WorkspaceMemberResponse> getWorkspaceMembers(UUID workspaceId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        WorkspaceMember currentUserMembership = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Membership related to this Workspace was not found."
                ));

        Page<WorkspaceMember> workspaceMembers = workspaceMemberRepository.findAllByWorkspaceId(workspaceId, pageable);

        return workspaceMembers.map(workspaceMemberMapper::toWorkspaceMemberResponse);
    }

    @Override
    @Transactional
    public void removeWorkspaceMember(UUID workspaceId, UUID userId) {
        UUID currentUserId = jwtAuthUtil.getCurrentUserId();

        WorkspaceMember currentUserMembership = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Membership related to this Workspace was not found."
                ));

        WorkspaceMember workspaceMember = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Membership related to this Workspace was not found."
                ));

        if(!rolePolicy.canRemoveMember(currentUserMembership.getRole(), workspaceMember.getRole())) {
            throw new ForbiddenException(
                    ErrorCode.WORKSPACE_ROLE_REQUIRED,
                    "You are not allowed to remove workspace members with this role"
            );
        }

        workspaceMemberRepository.delete(workspaceMember);

        List<MeetingParticipant> activeParticipants = meetingParticipantRepository
                .findAllByWorkspaceAndStatusAndUser(workspaceId, MeetingStatus.LIVE, userId);
        for (MeetingParticipant participant : activeParticipants) {
            try {
                liveKitService.removeParticipant(participant.getMeeting().getRoomName(), userId.toString());
            } catch (RuntimeException ex) {
                log.warn("Failed to remove userId={} from LiveKit room={} after workspace removal",
                        userId, participant.getMeeting().getRoomName(), ex);
            }
        }

        List<WorkspaceBoard> boards = workspaceBoardRepository.findAllByWorkspaceId(workspaceId);
        for (WorkspaceBoard board : boards) {
            boardPresenceService.clearUserPresenceInBoard(board.getId(), userId);
        }
    }

}
