package com.project.eventconnect.shared.enums;
public enum Permission {

    //ADMIN permissions
    MANAGE_USERS("manage_users"),
    MANAGE_ORGANIZERS("manage_organizers"),
    MANAGE_ATTENDEES("manage_attendees"),
    APPROVE_BOOKINGS("approve_bookings"),
    REJECT_BOOKINGS("reject_bookings"),
    VIEW_ANALYTICS("view_analytics"),
    VIEW_REVENUE("view_revenue"),
    TRACK_EVENTS("track_events"),

    // Organizer permissions
    CREATE_EVENT("create_event"),
    UPDATE_EVENT("update_event"),
    DELETE_EVENT("delete_event"),
    SET_TICKET_PRICING("set_ticket_pricing"),
    VIEW_BOOKINGS("view_bookings"),
    VIEW_EVENT_ANALYTICS("view_event_analytics"),

    // Attendee permissions
    BROWSE_EVENTS("browse_events"),
    BOOK_TICKET("book_ticket"),
    CANCEL_BOOKING("cancel_booking"),
    VIEW_BOOKING_HISTORY("view_booking_history");

    private final String permissionCode;

    Permission(String permissionCode) {
        this.permissionCode = permissionCode;
    }

    public String getPermissionCode() {
        return permissionCode;
    }
}
