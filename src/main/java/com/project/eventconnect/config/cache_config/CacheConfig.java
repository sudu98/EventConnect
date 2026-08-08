package com.project.eventconnect.config.cache_config;


public final class CacheConfig {

    public static final String USER_BY_ID_CACHE = "userby.id";
    public static final String USER_LIST_CACHE = "users.list";
    public static final String ORGANIZER_BY_ID_CACHE = "organizerby.id";
    public static final String ORGANIZER_LIST_CACHE = "organizers.list";

    public static final String EVENT_BY_ID_CACHE = "eventby.id";
    public static final String EVENT_LIST_CACHE = "events.list";

    public static final String TICKET_BY_NUMBER_CACHE = "ticket.by.number";
    public static final String TICKET_BY_ATTENDEE_CACHE = "tickets.attendee";
    public static final String TICKET_BY_EVENT_CACHE = "tickets.event";
    public static final String TICKET_CHECKED_IN_EVENT_CACHE = "tickets.event.checkedin";
    public static final String BOOKING_BY_ID_CACHE = "booking.by.id";
    public static final String BOOKING_LIST_CACHE = "booking.list";

    public static final String NOTIFICATION_BY_ID_CACHE = "notification.by.id";
    public static final String NOTIFICATION_USER_CACHE = "notification.user.cache";
    public static final String NOTIFICATION_UNREAD_COUNT_CACHE = "notification.unread.count";

    public static final String EVENT_RATING_SUMMARY_CACHE = "rating.summary.event";

    // Recommendation caches are cleared wholesale on any rating write: one new
    // rating perturbs similarities right across the matrix, so evicting a
    // single key would leave every other attendee reading a stale model.
    public static final String RECOMMENDATION_BY_ATTENDEE_CACHE = "recommendations.attendee";
    public static final String SIMILAR_EVENTS_CACHE = "recommendations.similar";


    private CacheConfig() {
    }
}