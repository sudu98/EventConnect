package com.project.eventconnect.modules.auth.dto.response;

import com.project.eventconnect.shared.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class RegisterResponse implements Serializable {
    private Long userId;
    private String email;
    private Role role;
    private String message;
}
