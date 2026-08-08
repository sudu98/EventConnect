package com.project.eventconnect.modules.venue.exception;

public class VenueAlreadyExistsException extends RuntimeException {

    public VenueAlreadyExistsException(String name, String address, String city) {
        super("Venue already exists with name=" + name + ", address=" + address + ", city=" + city);
    }
}
