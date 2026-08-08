package com.project.eventconnect.modules.auth.controller;

import com.project.eventconnect.modules.auth.dto.request.ForgotPasswordRequest;
import com.project.eventconnect.modules.auth.dto.request.LoginRequest;
import com.project.eventconnect.modules.auth.dto.request.RefreshTokenRequest;
import com.project.eventconnect.modules.auth.dto.request.RegisterRequest;
import com.project.eventconnect.modules.auth.dto.request.ResetPasswordRequest;
import com.project.eventconnect.modules.auth.dto.response.AuthResponse;
import com.project.eventconnect.modules.auth.dto.response.RegisterResponse;
import com.project.eventconnect.modules.auth.service.AuthService;
import com.project.eventconnect.modules.auth.service.ForgotPasswordService;
import com.project.eventconnect.shared.resource.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {

    private final AuthService authService;
    private final ForgotPasswordService forgotPasswordService;

    /** Deliberately generic: the reply is identical whether or not the email exists. */
    private static final String RESET_REQUESTED_MESSAGE =
            "If an account exists for that email, a reset link is on its way.";

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(authService.register(request));
    }

    /**
     * Creates privileged accounts (including other administrators). Locked to
     * ROLE_ADMIN in SecurityConfig, so it is unreachable from public signup —
     * an administrator can only ever be created by an existing administrator.
     */
    @PostMapping("/admin/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RegisterResponse> registerPrivileged(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(authService.registerPrivileged(request));
    }

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @PostMapping("/refresh")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.success(authService.refresh(request.getRefreshToken()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<String> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request.getRefreshToken());
        return ApiResponse.success("Signed out.");
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        forgotPasswordService.requestReset(request.getEmail());
        return ApiResponse.success(RESET_REQUESTED_MESSAGE);
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        forgotPasswordService.resetPassword(request.getToken(), request.getNewPassword());
        return ApiResponse.success("Password updated. You can now sign in with your new password.");
    }
}