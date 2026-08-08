package com.project.eventconnect.modules.user.exception;

import com.project.eventconnect.shared.exception.BaseException;
import org.springframework.http.HttpStatus;

public class UserAlreadyExistsException extends BaseException {

    public UserAlreadyExistsException(String email) {
        super("User already exists with email: " + email,
                HttpStatus.BAD_REQUEST,
                "USER_ALREADY_EXISTS");
    }
}