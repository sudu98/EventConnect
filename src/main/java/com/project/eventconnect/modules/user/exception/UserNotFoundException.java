package com.project.eventconnect.modules.user.exception;

import com.project.eventconnect.shared.exception.BaseException;
import org.springframework.http.HttpStatus;

public class UserNotFoundException extends BaseException {
    public UserNotFoundException(Long id) {
        super("User not found with id: " + id,
                HttpStatus.NOT_FOUND,
                "USER_NOT_FOUND");
    }
}