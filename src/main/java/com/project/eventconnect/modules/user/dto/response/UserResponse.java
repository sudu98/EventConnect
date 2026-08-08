package com.project.eventconnect.modules.user.dto.response;


import com.project.eventconnect.modules.user.enums.UserStatus;
import com.project.eventconnect.shared.enums.Role;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;


@Getter
@AllArgsConstructor
public class UserResponse implements Serializable {

    private Long id;

    private String firstName;

    private String lastName;

    private String email;

    private Role role;

    private UserStatus status;

    private LocalDateTime createdAt;

    private LocalDateTime modifiedAt;

}
