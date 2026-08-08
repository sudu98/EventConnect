package com.project.eventconnect.modules.organizer_profile.exception;

public class OrganizerValidationException extends RuntimeException {
    public OrganizerValidationException(String message) {
        super ("Organizer Validation Failed" + message);
    }
}