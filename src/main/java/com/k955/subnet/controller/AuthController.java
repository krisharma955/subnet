package com.k955.subnet.controller;

import com.k955.subnet.dtos.Auth.AuthResponse;
import com.k955.subnet.dtos.Auth.LoginRequest;
import com.k955.subnet.dtos.Auth.SignupRequest;
import com.k955.subnet.exception.ClerkAuthException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.service.AuthService;
import com.k955.subnet.service.ClerkAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final ClerkAuthService clerkAuthService;

    @PostMapping("/signup")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest signupRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signup(signupRequest));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        return ResponseEntity.ok(authService.login(loginRequest));
    }

    @PostMapping("/oauth/clerk")
    public ResponseEntity<AuthResponse> clerkOauth(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
        String clerkToken = extractBearerToken(authorization);

        try {
            return ResponseEntity.ok(clerkAuthService.authenticate(clerkToken));
        } catch (DataIntegrityViolationException exception) {
            try {
                return ResponseEntity.ok(clerkAuthService.authenticate(clerkToken));
            } catch (DataIntegrityViolationException retryException) {
                throw new ClerkAuthException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        ErrorCode.CLERK_UPSTREAM_ERROR,
                        "Could not complete authentication. Please retry."
                );
            }
        }
    }

    private String extractBearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ClerkAuthException(
                    HttpStatus.UNAUTHORIZED, ErrorCode.CLERK_AUTH_FAILED, "Missing Bearer token."
            );
        }

        String token = authorization.substring(7).trim();
        if (token.isEmpty() || token.contains(" ")) {
            throw new ClerkAuthException(
                    HttpStatus.UNAUTHORIZED, ErrorCode.CLERK_AUTH_FAILED, "Malformed Authorization header."
            );
        }

        return token;
    }

}
