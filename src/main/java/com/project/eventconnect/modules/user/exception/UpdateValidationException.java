package com.project.eventconnect.modules.user.exception;
import com.project.eventconnect.shared.exception.BaseException;
import org.springframework.http.HttpStatus;

public class UpdateValidationException extends BaseException {

    public UpdateValidationException(String message) {
        super(message, HttpStatus.BAD_REQUEST, "UPDATE_VALIDATION_FAILED" + message);
    }
}