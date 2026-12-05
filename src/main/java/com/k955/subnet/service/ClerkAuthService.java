package com.k955.subnet.service;

import com.k955.subnet.dtos.Auth.AuthResponse;

public interface ClerkAuthService {

    AuthResponse authenticate(String clerkToken);

}
