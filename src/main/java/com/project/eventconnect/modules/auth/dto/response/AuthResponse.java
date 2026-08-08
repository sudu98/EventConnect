package com.project.eventconnect.modules.auth.dto.response;

import com.project.eventconnect.shared.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
public class AuthResponse implements Serializable {
    private Long userId;
    private String email;
    private Role role;
    private String accessToken;
    private Long expiresIn;
    /** Exchanged at /auth/refresh for a new access token once this one expires. */
    private String refreshToken;
}