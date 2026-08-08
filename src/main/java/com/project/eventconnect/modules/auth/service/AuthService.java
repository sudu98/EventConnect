package com.project.eventconnect.modules.auth.service;

import com.project.eventconnect.modules.auth.dto.request.LoginRequest;
import com.project.eventconnect.modules.auth.dto.request.RegisterRequest;
import com.project.eventconnect.modules.auth.dto.response.AuthResponse;
import com.project.eventconnect.modules.auth.dto.response.RegisterResponse;

public interface AuthService {

    AuthResponse login(LoginRequest request);

    /** Public self-service signup. Refuses to create administrators. */
    RegisterResponse register(RegisterRequest request);

    /**
     * Creates an account of any role, including ADMIN. Reachable only from the
     * admin-only endpoint — never from public signup.
     */
    RegisterResponse registerPrivileged(RegisterRequest request);

    /** Exchanges a valid refresh token for a fresh access token, rotating the refresh token. */
    AuthResponse refresh(String refreshToken);

    /** Revokes the supplied refresh token so it cannot be redeemed again. */
    void logout(String refreshToken);

}
