package com.k955.subnet.security;

import com.k955.subnet.entity.User;
import com.k955.subnet.entity.WorkspaceBoard;
import com.k955.subnet.enums.User.UserStatus;
import com.k955.subnet.repository.UserRepository;
import com.k955.subnet.repository.WorkspaceBoardRepository;
import com.k955.subnet.repository.WorkspaceMemberRepository;
import com.k955.subnet.repository.ChannelMemberRepository;
import com.k955.subnet.repository.MessageRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private static final Pattern BOARD_TOPIC_PATTERN =
            Pattern.compile("^/topic/boards/([0-9a-fA-F-]{36})/(events|presence)$");
    private static final Pattern BOARD_SEND_PATTERN =
            Pattern.compile("^/app/boards/([0-9a-fA-F-]{36})/(update|cursor|selection)$");
    private static final Pattern CHANNEL_TOPIC_PATTERN =
            Pattern.compile("^/topic/channels/([0-9a-fA-F-]{36})/messages$");
    private static final Pattern CHANNEL_SEND_PATTERN =
            Pattern.compile("^/app/channels/([0-9a-fA-F-]{36})/messages$");
    private static final Pattern CHANNEL_REPLY_SEND_PATTERN =
            Pattern.compile("^/app/channels/([0-9a-fA-F-]{36})/messages/([0-9a-fA-F-]{36})/replies$");
    private static final Pattern CHANNEL_MESSAGE_ACTION_PATTERN =
            Pattern.compile("^/app/channels/([0-9a-fA-F-]{36})/messages/([0-9a-fA-F-]{36})/(edit|delete|reactions|reactions/remove|pin|pin/remove)$");
    private static final Pattern CHANNEL_TYPING_PATTERN =
            Pattern.compile("^/app/channels/([0-9a-fA-F-]{36})/typing$");

    private final JwtAuthUtil jwtAuthUtil;
    private final UserRepository userRepository;
    private final CustomUserDetailsService customUserDetailsService;
    private final WorkspaceBoardRepository workspaceBoardRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final MessageRepository messageRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        switch (accessor.getCommand()) {
            case CONNECT -> handleConnect(accessor);
            case SUBSCRIBE -> handleSubscribe(accessor);
            case SEND -> handleSend(accessor);
            default -> {
            }
        }

        return message;
    }

    private void handleConnect(StompHeaderAccessor accessor) {
        if (accessor.getUser() != null) {
            return;
        }

        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new MessageDeliveryException("Missing or invalid Authorization header for WebSocket CONNECT.");
        }

        String token = authHeader.substring(7).trim();
        try {
            Claims claims = jwtAuthUtil.extractClaims(token);
            String email = claims.getSubject();
            if (email == null || email.isBlank()) {
                throw new JwtException("Invalid JWT subject");
            }

            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new MessageDeliveryException("User not found."));

            if (!jwtAuthUtil.isTokenValid(user, token) || user.getStatus() != UserStatus.ACTIVE) {
                throw new MessageDeliveryException("Invalid, expired, or inactive user token.");
            }

            UserDetails userDetails = customUserDetailsService.loadUserByUsername(email);
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    userDetails,
                    null,
                    userDetails.getAuthorities()
            );
            accessor.setUser(authentication);
        } catch (JwtException | IllegalArgumentException ex) {
            log.warn("WebSocket CONNECT authentication failed: {}", ex.getMessage());
            throw new MessageDeliveryException("WebSocket authentication failed.");
        }
    }

    private void handleSubscribe(StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        if (principal == null) {
            throw new MessageDeliveryException("Unauthenticated WebSocket SUBSCRIBE.");
        }

        String destination = accessor.getDestination();
        if (destination == null) {
            throw new MessageDeliveryException("Missing subscription destination.");
        }

        if (destination.equals("/user/queue/notifications")) return;

        Matcher matcher = BOARD_TOPIC_PATTERN.matcher(destination);
        if (matcher.matches()) {
            UUID boardId = UUID.fromString(matcher.group(1));
            User user = findUser(principal);
            WorkspaceBoard board = workspaceBoardRepository.findById(boardId)
                    .orElseThrow(() -> new MessageDeliveryException("Board not found."));
            boolean isMember = workspaceMemberRepository.existsByWorkspaceIdAndUserId(board.getWorkspace().getId(), user.getId());
            if (!isMember) throw new MessageDeliveryException("Access denied to board subscription.");
            return;
        }

        Matcher channelMatcher = CHANNEL_TOPIC_PATTERN.matcher(destination);
        if (!channelMatcher.matches()) {
            throw new MessageDeliveryException("Unsupported or unauthorized WebSocket destination: " + destination);
        }
        requireChannelMember(UUID.fromString(channelMatcher.group(1)), principal);
    }

    private void handleSend(StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        if (principal == null) {
            throw new MessageDeliveryException("Unauthenticated WebSocket SEND.");
        }

        String destination = accessor.getDestination();
        if (destination == null) {
            throw new MessageDeliveryException("Missing send destination.");
        }

        if (BOARD_SEND_PATTERN.matcher(destination).matches()) return;
        Matcher matcher = CHANNEL_SEND_PATTERN.matcher(destination);
        if (matcher.matches()) {
            requireChannelMember(UUID.fromString(matcher.group(1)), principal);
            return;
        }
        matcher = CHANNEL_REPLY_SEND_PATTERN.matcher(destination);
        if (matcher.matches()) {
            UUID channelId = UUID.fromString(matcher.group(1));
            UUID messageId = UUID.fromString(matcher.group(2));
            requireChannelMember(channelId, principal);
            boolean parentInChannel = messageRepository.findById(messageId)
                    .map(message -> message.getChannel().getId().equals(channelId))
                    .orElse(false);
            if (!parentInChannel) throw new MessageDeliveryException("Reply parent not found in channel.");
            return;
        }
        matcher = CHANNEL_MESSAGE_ACTION_PATTERN.matcher(destination);
        if (matcher.matches()) {
            UUID channelId = UUID.fromString(matcher.group(1));
            UUID messageId = UUID.fromString(matcher.group(2));
            requireChannelMember(channelId, principal);
            boolean messageInChannel = messageRepository.findById(messageId)
                    .map(message -> message.getChannel().getId().equals(channelId))
                    .orElse(false);
            if (!messageInChannel) throw new MessageDeliveryException("Message not found in channel.");
            return;
        }
        matcher = CHANNEL_TYPING_PATTERN.matcher(destination);
        if (matcher.matches()) {
            requireChannelMember(UUID.fromString(matcher.group(1)), principal);
            return;
        }
        throw new MessageDeliveryException("Unsupported or unauthorized WebSocket destination: " + destination);
    }

    private User findUser(Principal principal) {
        return userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new MessageDeliveryException("Authenticated user not found."));
    }

    private void requireChannelMember(UUID channelId, Principal principal) {
        User user = findUser(principal);
        if (!channelMemberRepository.existsByChannelIdAndUserId(channelId, user.getId())) {
            throw new MessageDeliveryException("Access denied to channel.");
        }
    }
}
