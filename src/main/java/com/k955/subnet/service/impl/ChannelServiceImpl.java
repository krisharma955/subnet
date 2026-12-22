package com.k955.subnet.service.impl;

import com.k955.subnet.dtos.Channel.ChannelResponse;
import com.k955.subnet.dtos.Channel.CreateChannelRequest;
import com.k955.subnet.dtos.Channel.UpdateChannelRequest;
import com.k955.subnet.dtos.Channel.ChannelAccessStateResponse;
import com.k955.subnet.dtos.Channel.ChannelDiscoveryResponse;
import com.k955.subnet.dtos.ChannelJoinRequest.ChannelJoinRequestResponse;
import com.k955.subnet.dtos.ChannelJoinRequest.ChannelJoinRequestReviewResponse;
import com.k955.subnet.entity.*;
import com.k955.subnet.enums.Channel.Type;
import com.k955.subnet.enums.ChannelJoinRequest.Status;
import com.k955.subnet.enums.WorkspaceMember.Role;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ConflictException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ForbiddenException;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.mapper.ChannelJoinRequestMapper;
import com.k955.subnet.mapper.ChannelMapper;
import com.k955.subnet.repository.*;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.ChannelService;
import com.k955.subnet.service.NotificationService;
import com.k955.subnet.enums.Notification.NotificationReferenceType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChannelServiceImpl implements ChannelService {

    private final ChannelRepository channelRepository;
    private final JwtAuthUtil jwtAuthUtil;
    private final UserRepository userRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceRepository workspaceRepository;
    private final ChannelMapper channelMapper;
    private final ChannelMemberRepository channelMemberRepository;
    private final ChannelJoinRequestRepository channelJoinRequestRepository;
    private final ChannelJoinRequestMapper channelJoinRequestMapper;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public ChannelResponse createChannel(UUID workspaceId, CreateChannelRequest createChannelRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        WorkspaceMember workspaceMember = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Membership related to this Workspace was not found."
                ));

        Role role = workspaceMember.getRole();
        if(!role.equals(Role.OWNER) && !role.equals(Role.ADMIN)) {
            throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "Only workspace owners and admins can create channels.");
        }

        boolean exists = channelRepository.existsByWorkspaceIdAndName(workspaceId, createChannelRequest.name());
        if(exists) throw new ConflictException(ErrorCode.CHANNEL_NAME_ALREADY_EXISTS, "A channel with this name already exists in the workspace.");

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "The User Details can't be loaded at the moment. Try Later!"
                ));

        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_NOT_FOUND, "The Workspace Details can't be loaded at the moment. Try Later!"
                ));

        Channel channel = Channel.builder()
                .workspace(workspace)
                .name(createChannelRequest.name())
                .description(createChannelRequest.description())
                .type(createChannelRequest.type())
                .createdBy(user)
                .build();
        Channel saved = channelRepository.save(channel);

        ChannelMember channelMember = ChannelMember.builder()
                .channel(channel)
                .user(user)
                .role(com.k955.subnet.enums.ChannelMember.Role.ADMIN)
                .build();
        channelMemberRepository.save(channelMember);

        if (saved.getType() == Type.PRIVATE) provisionWorkspaceOwners(saved);

        return channelMapper.toChannelResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelResponse getChannelById(UUID channelId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        ChannelMember channelMember = channelMemberRepository.findByChannelIdAndUserId(channelId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Membership related to this Channel was not found."
                ));

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at the moment. Try Later!"
                ));

        return channelMapper.toChannelResponse(channel);
    }

    @Override
    @Transactional
    public ChannelResponse updateChannel(UUID channelId, UpdateChannelRequest updateChannelRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        ChannelMember channelMember = channelMemberRepository.findByChannelIdAndUserId(channelId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Membership related to this Channel was not found."
                ));

        com.k955.subnet.enums.ChannelMember.Role role = channelMember.getRole();
        if(!role.equals(com.k955.subnet.enums.ChannelMember.Role.ADMIN)) {
            throw new ForbiddenException(ErrorCode.CHANNEL_ROLE_REQUIRED, "Only channel admins can update channel details.");
        }

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at the moment. Try Later!"
                ));

        if(updateChannelRequest.name() != null && !updateChannelRequest.name().isBlank()) {
            channel.setName(updateChannelRequest.name());
        }

        if(updateChannelRequest.description() != null && !updateChannelRequest.description().isBlank()) {
            channel.setDescription(updateChannelRequest.description());
        }

        if(updateChannelRequest.type() != null) {
            channel.setType(updateChannelRequest.type());
        }

        Channel saved = channelRepository.save(channel);
        if (saved.getType() == Type.PRIVATE) provisionWorkspaceOwners(saved);

        return channelMapper.toChannelResponse(saved);
    }

    @Override
    @Transactional
    public void deleteChannel(UUID channelId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        ChannelMember channelMember = channelMemberRepository.findByChannelIdAndUserId(channelId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Membership related to this Channel was not found."
                ));

        com.k955.subnet.enums.ChannelMember.Role role = channelMember.getRole();
        if(!role.equals(com.k955.subnet.enums.ChannelMember.Role.ADMIN)) {
            throw new ForbiddenException(ErrorCode.CHANNEL_ROLE_REQUIRED, "Only channel admins can delete a channel.");
        }

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at the moment. Try Later!"
                ));

        channelRepository.delete(channel);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ChannelResponse> getDiscoverableChannels(UUID workspaceId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        boolean workspaceMembership = workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, userId);
        if(!workspaceMembership) {
            throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "You must be a workspace member to discover channels.");
        }

        return channelRepository.findDiscoverableByWorkspaceIdForUser(workspaceId, userId, pageable)
                .map(channelMapper::toChannelResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ChannelDiscoveryResponse> getChannelDiscovery(UUID workspaceId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        if (!workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "You must be a workspace member to discover channels.");
        }

        Page<Channel> channels = channelRepository.findAllByWorkspaceId(workspaceId, pageable);
        List<UUID> channelIds = channels.getContent().stream().map(Channel::getId).toList();
        if (channelIds.isEmpty()) return channels.map(channel -> toDiscoveryResponse(channel, false, null));

        Set<UUID> memberChannelIds = new HashSet<>();
        channelMemberRepository.findAllByUserIdAndChannelIdIn(userId, channelIds)
                .forEach(member -> memberChannelIds.add(member.getChannel().getId()));

        Map<UUID, ChannelJoinRequest> latestRequests = new HashMap<>();
        channelJoinRequestRepository.findAllByUserIdAndChannelIdInOrderByRequestedAtDesc(userId, channelIds)
                .forEach(request -> latestRequests.putIfAbsent(request.getChannel().getId(), request));

        return channels.map(channel -> toDiscoveryResponse(
                channel,
                memberChannelIds.contains(channel.getId()),
                latestRequests.get(channel.getId())
        ));
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelAccessStateResponse getChannelAccessState(UUID channelId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.CHANNEL_NOT_FOUND, "Channel not found."));
        if (!workspaceMemberRepository.existsByWorkspaceIdAndUserId(channel.getWorkspace().getId(), userId)) {
            throw new ResourceNotFoundException(ErrorCode.CHANNEL_NOT_FOUND, "Channel not found.");
        }

        boolean isMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        ChannelJoinRequest request = channelJoinRequestRepository
                .findFirstByChannelIdAndUserIdOrderByRequestedAtDesc(channelId, userId)
                .orElse(null);
        Status status = request == null ? null : request.getStatus();
        boolean canJoin = channel.getType() == Type.PUBLIC && !isMember;
        boolean canRequestAccess = channel.getType() == Type.PRIVATE && !isMember
                && status != Status.PENDING;
        return new ChannelAccessStateResponse(
                channelId,
                channel.getType(),
                isMember,
                status,
                request == null ? null : request.getId(),
                canJoin,
                canRequestAccess
        );
    }

    @Override
    @Transactional
    public void joinPublicChannel(UUID channelId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at the moment. Try Later!"
                ));

        boolean workspaceMembership = workspaceMemberRepository
                .existsByWorkspaceIdAndUserId(channel.getWorkspace().getId(), userId);
        if(!workspaceMembership) throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "You must be a workspace member to join this channel.");

        if(channel.getType().equals(Type.PRIVATE)) {
            throw new BadRequestException(ErrorCode.CHANNEL_ACCESS_REQUEST_REQUIRED, "This is a private channel. Request access before joining.");
        }

        boolean alreadyMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(alreadyMember) {
            throw new ConflictException(ErrorCode.ALREADY_A_MEMBER, "You are already a member of this channel.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "The User Details can't be loaded at the moment. Try Later!"
                ));

        ChannelMember newChannelMember = ChannelMember.builder()
                .channel(channel)
                .user(user)
                .role(com.k955.subnet.enums.ChannelMember.Role.MEMBER)
                .build();
        channelMemberRepository.save(newChannelMember);
    }

    @Override
    @Transactional
    public void leaveChannel(UUID channelId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        ChannelMember channelMember = channelMemberRepository.findByChannelIdAndUserId(channelId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_MEMBERSHIP_NOT_FOUND, "Your Membership related to this Channel was not found."
                ));

        channelMemberRepository.delete(channelMember);
    }

    @Override
    @Transactional
    public ChannelJoinRequestResponse requestPrivateChannelAccess(UUID channelId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at the moment. Try Later!"
                ));

        boolean workspaceMembership = workspaceMemberRepository
                .existsByWorkspaceIdAndUserId(channel.getWorkspace().getId(), userId);
        if(!workspaceMembership) throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "You must be a workspace member to request channel access.");

        if(!channel.getType().equals(Type.PRIVATE)) {
            throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "This channel is public. Join it directly instead.");
        }

        boolean alreadyMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, userId);
        if(alreadyMember) {
            throw new ConflictException(ErrorCode.ALREADY_A_MEMBER, "You already have access to this channel.");
        }

        boolean hasPendingRequest = channelJoinRequestRepository
                .existsByChannelIdAndUserIdAndStatus(channelId, userId, Status.PENDING);
        if(hasPendingRequest) {
            throw new ConflictException(ErrorCode.REQUEST_ALREADY_PENDING, "You already have a pending request for this channel.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "The User Details can't be loaded at the moment. Try Later!"
                ));

        ChannelJoinRequest channelJoinRequest = ChannelJoinRequest.builder()
                .channel(channel)
                .user(user)
                .build();
        ChannelJoinRequest saved;
        try {
            saved = channelJoinRequestRepository.saveAndFlush(channelJoinRequest);
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException(ErrorCode.REQUEST_ALREADY_PENDING, "A pending request already exists for this channel.");
        }
        notifyRequestReviewers(saved, user);

        return channelJoinRequestMapper.toChannelJoinRequestResponse(saved);
    }

    @Override
    @Transactional
    public void cancelJoinRequest(UUID channelId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at the moment. Try Later!"
                ));

        boolean workspaceMembership = workspaceMemberRepository
                .existsByWorkspaceIdAndUserId(channel.getWorkspace().getId(), userId);
        if(!workspaceMembership) throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "You must be a workspace member to cancel a channel access request.");

        ChannelJoinRequest channelJoinRequest = channelJoinRequestRepository
                .findFirstByChannelIdAndUserIdOrderByRequestedAtDesc(channelId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_JOIN_REQUEST_NOT_FOUND, "Join Request not found!"
                ));

        if(!channelJoinRequest.getStatus().equals(Status.PENDING)) {
            throw new ConflictException(ErrorCode.REQUEST_NOT_PENDING, "Only pending requests can be cancelled.");
        }

        channelJoinRequest.setStatus(Status.CANCELLED);
        channelJoinRequestRepository.save(channelJoinRequest);
    }

    @Override
    @Transactional
    public ChannelJoinRequestResponse approveRequest(UUID channelId, UUID requestId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at the moment. Try Later!"
                ));
        requireCanReviewRequests(channel, userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "The User Details can't be loaded at the moment. Try Later!"
                ));

        ChannelJoinRequest channelJoinRequest = channelJoinRequestRepository
                .findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_JOIN_REQUEST_NOT_FOUND, "Join Request not found!"
                ));

        if(!channelJoinRequest.getChannel().getId().equals(channelId)) {
            throw new ResourceNotFoundException(ErrorCode.CHANNEL_JOIN_REQUEST_NOT_FOUND, "Channel access request not found.");
        }

        if(!channelJoinRequest.getStatus().equals(Status.PENDING)) {
            throw new ConflictException(ErrorCode.REQUEST_NOT_PENDING, "This request has already been reviewed.");
        }

        User newMember = userRepository.findById(channelJoinRequest.getUser().getId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                ErrorCode.USER_NOT_FOUND, "The requested user's details can't be loaded at the moment."
                        ));

        boolean alreadyMember = channelMemberRepository.existsByChannelIdAndUserId(channelId, newMember.getId());
        if(alreadyMember) {
            throw new ConflictException(ErrorCode.ALREADY_A_MEMBER, "The requested user already has access to this channel.");
        }

        channelJoinRequest.setStatus(Status.APPROVED);
        channelJoinRequest.setReviewedBy(user);
        channelJoinRequest.setReviewedAt(Instant.now());

        ChannelJoinRequest saved = channelJoinRequestRepository.save(channelJoinRequest);

        ChannelMember newChannelMember = ChannelMember.builder()
                .channel(channel)
                .user(newMember)
                .role(com.k955.subnet.enums.ChannelMember.Role.MEMBER)
                .addedBy(user)
                .build();
        channelMemberRepository.save(newChannelMember);
        notificationService.createNotification(
                channelJoinRequest.getUser(),
                user,
                com.k955.subnet.enums.Notification.Type.CHANNEL_REQUEST,
                "Your request to join #" + channel.getName() + " was approved",
                "You can now open the channel.",
                NotificationReferenceType.CHANNEL_JOIN_REQUEST,
                saved.getId(),
                channel.getWorkspace(),
                channel
        );

        return channelJoinRequestMapper.toChannelJoinRequestResponse(saved);
    }

    @Override
    @Transactional
    public ChannelJoinRequestResponse rejectRequest(UUID channelId, UUID requestId) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_NOT_FOUND, "The Channel Details can't be loaded at the moment. Try Later!"
                ));
        requireCanReviewRequests(channel, userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_NOT_FOUND, "The User Details can't be loaded at the moment. Try Later!"
                ));

        ChannelJoinRequest channelJoinRequest = channelJoinRequestRepository
                .findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHANNEL_JOIN_REQUEST_NOT_FOUND, "Join Request not found!"
                ));

        if(!channelJoinRequest.getChannel().getId().equals(channelId)) {
            throw new ResourceNotFoundException(ErrorCode.CHANNEL_JOIN_REQUEST_NOT_FOUND, "Channel access request not found.");
        }

        if(!channelJoinRequest.getStatus().equals(Status.PENDING)) {
            throw new ConflictException(ErrorCode.REQUEST_NOT_PENDING, "This request has already been reviewed.");
        }

        channelJoinRequest.setStatus(Status.REJECTED);
        channelJoinRequest.setReviewedBy(user);
        channelJoinRequest.setReviewedAt(Instant.now());

        ChannelJoinRequest saved = channelJoinRequestRepository.save(channelJoinRequest);
        notificationService.createNotification(
                channelJoinRequest.getUser(),
                user,
                com.k955.subnet.enums.Notification.Type.CHANNEL_REQUEST,
                "Your request to join #" + channel.getName() + " was rejected",
                "Your request was reviewed by " + user.getName() + ".",
                NotificationReferenceType.CHANNEL_JOIN_REQUEST,
                saved.getId(),
                channel.getWorkspace(),
                channel
        );

        return channelJoinRequestMapper.toChannelJoinRequestResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ChannelJoinRequestReviewResponse> getPendingRequests(UUID channelId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.CHANNEL_NOT_FOUND, "Channel not found."));
        requireCanReviewRequests(channel, userId);
        return channelJoinRequestRepository.findAllByChannelIdAndStatus(channelId, Status.PENDING, pageable)
                .map(this::toReviewResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ChannelJoinRequestReviewResponse> getWorkspacePendingRequests(UUID workspaceId, Pageable pageable) {
        UUID userId = jwtAuthUtil.getCurrentUserId();
        WorkspaceMember membership = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WORKSPACE_MEMBER_NOT_FOUND, "Your Membership related to this Workspace was not found."
                ));
        if (membership.getRole() != Role.OWNER) {
            throw new ForbiddenException(ErrorCode.WORKSPACE_ROLE_REQUIRED, "Only workspace owners can review the workspace-wide request queue.");
        }
        return channelJoinRequestRepository.findAllByWorkspaceIdAndStatus(workspaceId, Status.PENDING, pageable)
                .map(this::toReviewResponse);
    }

    private ChannelDiscoveryResponse toDiscoveryResponse(
            Channel channel, boolean isMember, ChannelJoinRequest request
    ) {
        Status status = request == null ? null : request.getStatus();
        boolean canJoin = channel.getType() == Type.PUBLIC && !isMember;
        boolean canRequestAccess = channel.getType() == Type.PRIVATE && !isMember
                && status != Status.PENDING;
        return new ChannelDiscoveryResponse(
                channel.getId(),
                channel.getName(),
                channel.getDescription(),
                channel.getType(),
                channel.getWorkspace().getId(),
                channel.getCreatedAt(),
                channel.getUpdatedAt(),
                isMember,
                status,
                request == null ? null : request.getId(),
                canJoin,
                canRequestAccess
        );
    }

    private void requireCanReviewRequests(Channel channel, UUID userId) {
        boolean workspaceOwner = workspaceMemberRepository
                .findByWorkspaceIdAndUserId(channel.getWorkspace().getId(), userId)
                .map(membership -> membership.getRole() == Role.OWNER)
                .orElse(false);
        boolean channelApprover = channelMemberRepository.findByChannelIdAndUserId(channel.getId(), userId)
                .map(member -> member.getRole() == com.k955.subnet.enums.ChannelMember.Role.ADMIN
                        || member.getRole() == com.k955.subnet.enums.ChannelMember.Role.MODERATOR)
                .orElse(false);
        if (!workspaceOwner && !channelApprover) {
            throw new ForbiddenException(ErrorCode.CHANNEL_ROLE_REQUIRED, "Only channel admins, moderators, and workspace owners can review this request.");
        }
    }

    private void provisionWorkspaceOwners(Channel channel) {
        workspaceMemberRepository.findAllByWorkspaceIdAndRoleIn(channel.getWorkspace().getId(), List.of(Role.OWNER))
                .stream()
                .filter(owner -> !channelMemberRepository.existsByChannelIdAndUserId(channel.getId(), owner.getUser().getId()))
                .forEach(owner -> channelMemberRepository.save(ChannelMember.builder()
                        .channel(channel)
                        .user(owner.getUser())
                        .role(com.k955.subnet.enums.ChannelMember.Role.MEMBER)
                        .build()));
    }

    private ChannelJoinRequestReviewResponse toReviewResponse(ChannelJoinRequest request) {
        User requester = request.getUser();
        UserProfile profile = requester.getUserProfile();
        return new ChannelJoinRequestReviewResponse(
                request.getId(),
                request.getChannel().getId(),
                request.getChannel().getName(),
                requester.getId(),
                requester.getName(),
                profile == null ? null : profile.getUsername(),
                profile == null ? null : profile.getAvatarKey(),
                profile == null ? null : profile.getAvatarSeed(),
                request.getStatus(),
                request.getRequestedAt(),
                request.getReviewedBy() == null ? null : request.getReviewedBy().getId(),
                request.getReviewedAt()
        );
    }

    private void notifyRequestReviewers(ChannelJoinRequest request, User actor) {
        Map<UUID, User> recipients = new HashMap<>();
        channelMemberRepository.findAllByChannelId(request.getChannel().getId()).stream()
                .filter(member -> member.getRole() == com.k955.subnet.enums.ChannelMember.Role.ADMIN
                        || member.getRole() == com.k955.subnet.enums.ChannelMember.Role.MODERATOR)
                .forEach(member -> recipients.put(member.getUser().getId(), member.getUser()));
        workspaceMemberRepository.findAllByWorkspaceIdAndRoleIn(
                        request.getChannel().getWorkspace().getId(), List.of(Role.OWNER)
                )
                .forEach(member -> recipients.put(member.getUser().getId(), member.getUser()));
        recipients.remove(actor.getId());

        for (User recipient : recipients.values()) {
            notificationService.createNotification(
                    recipient,
                    actor,
                    com.k955.subnet.enums.Notification.Type.CHANNEL_REQUEST,
                    "Access requested for #" + request.getChannel().getName(),
                    actor.getName() + " requested access to the private channel.",
                    NotificationReferenceType.CHANNEL_JOIN_REQUEST,
                    request.getId(),
                    request.getChannel().getWorkspace(),
                    request.getChannel()
            );
        }
    }

}
