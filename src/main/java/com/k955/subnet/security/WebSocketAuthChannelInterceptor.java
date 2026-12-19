package com.k955.subnet.security;

import com.k955.subnet.entity.User;
import com.k955.subnet.entity.WorkspaceBoard;
import com.k955.subnet.enums.User.UserStatus;
import com.k955.subnet.repository.UserRepository;
import com.k955.subnet.repository.WorkspaceBoardRepository;
import com.k955.subnet.repository.WorkspaceMemberRepository;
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

    private final JwtAuthUtil jwtAuthUtil;
    private final UserRepository userRepository;
    private final CustomUserDetailsService customUserDetailsService;
    private final WorkspaceBoardRepository workspaceBoardRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;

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

        Matcher matcher = BOARD_TOPIC_PATTERN.matcher(destination);
        if (!matcher.matches()) {
            throw new MessageDeliveryException("Unsupported or unauthorized WebSocket destination: " + destination);
        }

        UUID boardId = UUID.fromString(matcher.group(1));
        User user = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new MessageDeliveryException("Authenticated user not found."));

        WorkspaceBoard board = workspaceBoardRepository.findById(boardId)
                .orElseThrow(() -> new MessageDeliveryException("Board not found."));

        boolean isMember = workspaceMemberRepository.existsByWorkspaceIdAndUserId(
                board.getWorkspace().getId(),
                user.getId()
        );
        if (!isMember) {
            throw new MessageDeliveryException("Access denied to board subscription.");
        }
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

        Matcher matcher = BOARD_SEND_PATTERN.matcher(destination);
        if (!matcher.matches()) {
            throw new MessageDeliveryException("Unsupported or unauthorized WebSocket destination: " + destination);
        }
    }
}
