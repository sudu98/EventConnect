package com.project.eventconnect.modules.venue.exception;

public class VenueNotFoundException extends RuntimeException {

    public VenueNotFoundException(Long venueId) {
        super("Venue not found with venueId=" + venueId);
    }

    public VenueNotFoundException(String message) {
        super(message);
    }
}

