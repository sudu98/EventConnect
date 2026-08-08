package com.project.eventconnect.shared.enums;

public enum Role {
    ADMIN,
    ORGANIZER,
    ATTENDEE;

    public String normalized() {
        return "ROLE_" + this.name();
    }
}