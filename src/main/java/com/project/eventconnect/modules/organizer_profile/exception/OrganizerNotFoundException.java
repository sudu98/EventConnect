package com.project.eventconnect.modules.organizer_profile.exception;

public class OrganizerNotFoundException extends RuntimeException {
    public OrganizerNotFoundException(Long organizerId) {
        super("Organizer not found with organizerId=" + organizerId);
    }

    public OrganizerNotFoundException(String message) {
        super(message);
    }
}
