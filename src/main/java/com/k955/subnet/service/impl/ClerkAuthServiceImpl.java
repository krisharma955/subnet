package com.k955.subnet.service.impl;

import com.k955.subnet.Util.UsernameGenerator;
import com.k955.subnet.client.ClerkUserClient;
import com.k955.subnet.client.ClerkUserClient.ClerkUser;
import com.k955.subnet.dtos.Auth.AuthResponse;
import com.k955.subnet.entity.User;
import com.k955.subnet.entity.UserProfile;
import com.k955.subnet.enums.User.UserStatus;
import com.k955.subnet.enums.UserProfile.AvatarType;
import com.k955.subnet.exception.ClerkAuthException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ForbiddenException;
import com.k955.subnet.mapper.UserMapper;
import com.k955.subnet.repository.UserProfileRepository;
import com.k955.subnet.repository.UserRepository;
import com.k955.subnet.security.ClerkTokenVerifier;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.ClerkAuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClerkAuthServiceImpl implements ClerkAuthService {

    private final ClerkTokenVerifier clerkTokenVerifier;
    private final ClerkUserClient clerkUserClient;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserMapper userMapper;
    private final JwtAuthUtil jwtAuthUtil;

    @Override
    @Transactional
    public AuthResponse authenticate(String clerkToken) {
        String clerkUserId = clerkTokenVerifier.verify(clerkToken);
        ClerkUser clerkUser = clerkUserClient.fetchUser(clerkUserId);

        if (!clerkUserId.equals(clerkUser.id())) {
            throw new ClerkAuthException(
                    HttpStatus.UNAUTHORIZED, ErrorCode.CLERK_AUTH_FAILED, "Clerk user mismatch."
            );
        }

        String email = clerkUser.email().trim().toLowerCase(Locale.ROOT);

        User existingUser = userRepository.findByClerkUserId(clerkUserId).orElse(null);
        if (existingUser != null) {
            ensureActive(existingUser);
            return authResponse(existingUser);
        }

        User emailMatch = userRepository.findByEmail(email).orElse(null);
        if (emailMatch != null) {
            throw new ClerkAuthException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ACCOUNT_LINK_REQUIRED,
                    "An account with this email already exists. Sign in with your password before linking."
            );
        }

        User user = User.builder()
                .name(clerkUser.name())
                .email(email)
                .clerkUserId(clerkUserId)
                .status(UserStatus.ACTIVE)
                .build();
        User savedUser = userRepository.save(user);

        UserProfile userProfile = UserProfile.builder()
                .user(savedUser)
                .username(UsernameGenerator.generateUniqueUsername(
                        savedUser.getName(),
                        savedUser.getEmail(),
                        userProfileRepository::existsByUsername
                ))
                .bio("")
                .avatarType(AvatarType.GENERATED)
                .avatarSeed(UUID.randomUUID().toString())
                .build();
        userProfileRepository.save(userProfile);

        return authResponse(savedUser);
    }

    private void ensureActive(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ForbiddenException(ErrorCode.ACCESS_DENIED, "This account is not active.");
        }
    }

    private AuthResponse authResponse(User user) {
        String token = jwtAuthUtil.generateAccessToken(user);
        return new AuthResponse(token, userMapper.toUserProfileResponse(user));
    }

}
