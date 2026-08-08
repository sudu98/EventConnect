package com.project.eventconnect.modules.user.dto.request;

import com.project.eventconnect.modules.user.enums.UserStatus;
import com.project.eventconnect.shared.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserRoleStatusRequest implements Serializable {
    private Role role;
    private UserStatus status;
}
