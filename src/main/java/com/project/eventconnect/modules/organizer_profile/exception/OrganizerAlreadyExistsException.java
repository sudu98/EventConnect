package com.project.eventconnect.modules.organizer_profile.exception;

public class OrganizerAlreadyExistsException extends RuntimeException {

    public OrganizerAlreadyExistsException(Long userId) {
        super("Organizer profile already exists for userId=" + userId);
    }
}
