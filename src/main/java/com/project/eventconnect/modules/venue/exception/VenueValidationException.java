package com.project.eventconnect.modules.venue.exception;

public class VenueValidationException extends RuntimeException {

    public VenueValidationException(String message) {
        super("Venue Validation Failed: " + message);
    }
}
