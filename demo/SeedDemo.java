import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Seeds the preconditions the demo needs: accounts, a catalogue, and proof of
 * attendance.
 *
 * <p>Deliberately does NOT seed ratings — those are posted through the real
 * REST API by the Playwright spec, because the rating flow is half of what is
 * being demonstrated. What is seeded here is only what the API cannot create
 * without side effects: confirmed bookings (which would otherwise require the
 * whole eSewa payment round trip) and events in the past.
 *
 * <p>Writes the resulting ids to demo-ids.json so the spec can address them.
 */
public class SeedDemo {

    static final String URL = "jdbc:postgresql://localhost:5432/eventconnect_demo";
    static final String PLACEHOLDER_IMG = "https://images.unsplash.com/photo-1505373877841-8d25f7d46678";
    static final LocalDateTime NOW = LocalDateTime.now();

    public static void main(String[] args) throws Exception {
        String hash = new BCryptPasswordEncoder().encode("Password123!");

        try (Connection c = DriverManager.getConnection(URL, "postgres", "root")) {
            c.setAutoCommit(false);

            // ---- reference data -------------------------------------------
            long techCat = category(c, "Technology & Innovation", "technology", 1);
            long musicCat = category(c, "Music & Concerts", "music", 2);
            long sportCat = category(c, "Sports & Fitness", "sports", 3);
            long venue = venue(c);

            long organizerUser = user(c, "Apex", "Events", "organizer@demo.test", hash, "ORGANIZER");
            long organizer = organizer(c, organizerUser);

            // ---- attendees -------------------------------------------------
            // Asha and Bikash share a taste; Chandra and Deepa share the
            // opposite one; Esha has never rated anything.
            Map<String, Long> attendees = new LinkedHashMap<>();
            attendees.put("asha", attendee(c, "Asha", "Sharma", "asha@demo.test", hash));
            attendees.put("bikash", attendee(c, "Bikash", "Thapa", "bikash@demo.test", hash));
            attendees.put("chandra", attendee(c, "Chandra", "Rai", "chandra@demo.test", hash));
            attendees.put("deepa", attendee(c, "Deepa", "Gurung", "deepa@demo.test", hash));
            attendees.put("esha", attendee(c, "Esha", "Karki", "esha@demo.test", hash));

            // ---- accounts that exist purely to fail the rating gate --------
            // An admin (wrong role for writing a rating) and an attendee who
            // never completed a profile (right role, nothing to attribute a
            // rating to).
            user(c, "Site", "Admin", "admin@demo.test", hash, "ADMIN");
            user(c, "Nabin", "Shrestha", "noprofile@demo.test", hash, "ATTENDEE");

            // ---- events that have already happened (these are rateable) ----
            Map<String, Long> past = new LinkedHashMap<>();
            past.put("techSummit", event(c, "Nepal Tech Summit 2026", techCat, organizer, venue,
                    NOW.minusDays(89), "COMPLETED"));
            past.put("aiWorkshop", event(c, "AI Builders Workshop", techCat, organizer, venue,
                    NOW.minusDays(54), "COMPLETED"));
            past.put("codeCamp", event(c, "Kathmandu Code Camp", techCat, organizer, venue,
                    NOW.minusDays(36), "COMPLETED"));
            past.put("acousticNight", event(c, "Himalayan Acoustic Night", musicCat, organizer, venue,
                    NOW.minusDays(77), "COMPLETED"));
            past.put("rockFestival", event(c, "Pokhara Rock Festival", musicCat, organizer, venue,
                    NOW.minusDays(40), "COMPLETED"));

            // ---- events still to come (these are the recommendation pool) --
            Map<String, Long> upcoming = new LinkedHashMap<>();
            upcoming.put("devFest", event(c, "Nepal DevFest 2026", techCat, organizer, venue,
                    NOW.plusDays(36), "UPCOMING"));
            upcoming.put("roboticsExpo", event(c, "Robotics & AI Expo", techCat, organizer, venue,
                    NOW.plusDays(50), "UPCOMING"));
            upcoming.put("folkEvening", event(c, "Sarangi Folk Evening", musicCat, organizer, venue,
                    NOW.plusDays(43), "UPCOMING"));
            upcoming.put("trailMarathon", event(c, "Everest Trail Marathon", sportCat, organizer, venue,
                    NOW.plusDays(57), "UPCOMING"));

            // ---- events that isolate one blocking rule each -----------------
            // Both already started, so the only thing standing between Asha and
            // a rating is the single rule each is designed to trip.
            Map<String, Long> blocked = new LinkedHashMap<>();
            blocked.put("calledOffGig", event(c, "Lakeside Jazz Night (called off)", musicCat,
                    organizer, venue, NOW.minusDays(20), "CANCELLED"));
            blocked.put("refundedShow", event(c, "Patan Heritage Walk", sportCat,
                    organizer, venue, NOW.minusDays(15), "COMPLETED"));

            // ---- proof of attendance ---------------------------------------
            // Everyone except Esha attended all five past events, so they are
            // eligible to rate them. Esha attended nothing, which is what makes
            // her the eligibility-gate and cold-start case.
            int bookings = 0;
            for (String who : List.of("asha", "bikash", "chandra", "deepa")) {
                for (Map.Entry<String, Long> e : past.entrySet()) {
                    booking(c, e.getValue(), attendees.get(who), "CONFIRMED");
                    bookings++;
                }
            }
            // Asha already holds a ticket for the Robotics Expo — a high-affinity
            // tech event that must therefore be absent from her recommendations.
            booking(c, upcoming.get("roboticsExpo"), attendees.get("asha"), "CONFIRMED");
            bookings++;

            // Asha attended the gig that was later called off — so only the
            // event's CANCELLED status can block her rating.
            booking(c, blocked.get("calledOffGig"), attendees.get("asha"), "CONFIRMED");
            bookings++;
            // ...and she cancelled her own booking for the heritage walk, so
            // only the missing CONFIRMED booking can block that one.
            booking(c, blocked.get("refundedShow"), attendees.get("asha"), "CANCELLED");
            bookings++;

            c.commit();

            Map<String, String> emails = new LinkedHashMap<>();
            for (String who : attendees.keySet()) {
                emails.put(who, who + "@demo.test");
            }
            emails.put("organizer", "organizer@demo.test");
            emails.put("admin", "admin@demo.test");
            emails.put("noProfile", "noprofile@demo.test");

            String json = """
                    {
                      "password": "Password123!",
                      "attendees": %s,
                      "emails": %s,
                      "past": %s,
                      "upcoming": %s,
                      "blocked": %s
                    }""".formatted(jsonMap(attendees), jsonStringMap(emails),
                    jsonMap(past), jsonMap(upcoming), jsonMap(blocked));

            java.nio.file.Files.writeString(java.nio.file.Path.of("demo-ids.json"), json);

            System.out.println("SEEDED");
            System.out.println("  attendees        : " + attendees);
            System.out.println("  blocked events   : " + blocked);
            System.out.println("  past events      : " + past);
            System.out.println("  upcoming events  : " + upcoming);
            System.out.println("  confirmed bookings: " + bookings);
            System.out.println("  ratings          : 0  (posted through the REST API by the spec)");
            System.out.println("  wrote demo-ids.json");
        }
    }

    static String jsonMap(Map<String, Long> map) {
        StringJoiner j = new StringJoiner(", ", "{", "}");
        map.forEach((k, v) -> j.add('"' + k + "\": " + v));
        return j.toString();
    }

    static String jsonStringMap(Map<String, String> map) {
        StringJoiner j = new StringJoiner(", ", "{", "}");
        map.forEach((k, v) -> j.add('"' + k + "\": \"" + v + '"'));
        return j.toString();
    }

    // -------------------------------------------------------------------
    static long insert(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    static long user(Connection c, String first, String last, String email, String hash, String role)
            throws SQLException {
        return insert(c, """
                INSERT INTO users (version, created_at, modified_at, first_name, last_name,
                                   email, password, role_request, user_status)
                VALUES (0, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE') RETURNING id
                """, NOW, NOW, first, last, email, hash, role);
    }

    static long attendee(Connection c, String first, String last, String email, String hash)
            throws SQLException {
        long userId = user(c, first, last, email, hash, "ATTENDEE");
        return insert(c, """
                INSERT INTO attendee_profile (version, created_at, modified_at, user_id, gender,
                                              current_address, profile_image_url,
                                              emergency_contact_name, emergency_contact_phone)
                VALUES (0, ?, ?, ?, 'OTHER', 'Kathmandu', ?, 'Demo Contact', '9800000000')
                RETURNING id
                """, NOW, NOW, userId, PLACEHOLDER_IMG);
    }

    static long organizer(Connection c, long userId) throws SQLException {
        return insert(c, """
                INSERT INTO organizer (version, created_at, modified_at, user_id, business_name,
                                       business_email, phone_number, organizer_type, organizer_status,
                                       pan_number, address, city_name, country_name, profile_image_url)
                VALUES (0, ?, ?, ?, 'Apex Event Management', 'apex@demo.test', '9800000001',
                        'BUSINESS', 'ACTIVE', 123456789, 'Durbar Marg', 'Kathmandu', 'Nepal', ?)
                RETURNING id
                """, NOW, NOW, userId, PLACEHOLDER_IMG);
    }

    static long category(Connection c, String name, String slug, int order) throws SQLException {
        return insert(c, """
                INSERT INTO category (version, created_at, modified_at, name, slug, category_img,
                                      display_order, status, is_featured)
                VALUES (0, ?, ?, ?, ?, ?, ?, 'ACTIVE', true) RETURNING id
                """, NOW, NOW, name, slug, PLACEHOLDER_IMG, order);
    }

    static long venue(Connection c) throws SQLException {
        return insert(c, """
                INSERT INTO venue (version, created_at, modified_at, name, venue_img, address,
                                   city, state, country, postal_code, capacity)
                VALUES (0, ?, ?, 'Bhrikuti Mandap Expo Centre', ?, 'Bhrikuti Mandap',
                        'Kathmandu', 'Bagmati', 'Nepal', '44600', 2000) RETURNING id
                """, NOW, NOW, PLACEHOLDER_IMG);
    }

    static long event(Connection c, String title, long categoryId, long organizerId, long venueId,
                      LocalDateTime start, String status) throws SQLException {
        return insert(c, """
                INSERT INTO event (version, created_at, modified_at, title, description, event_img,
                                   banner_image_url, start_date_time, end_date_time, status,
                                   ticket_limit, base_price, category_id, organizer_id, venue_id)
                VALUES (0, ?, ?, ?, ?, ?, ?, ?, ?, ?, 500, ?, ?, ?, ?) RETURNING id
                """, NOW, NOW, title, "Seeded for the collaborative filtering demonstration.",
                PLACEHOLDER_IMG, PLACEHOLDER_IMG, start, start.plusHours(6), status,
                new BigDecimal("1500.00"), categoryId, organizerId, venueId);
    }

    static void booking(Connection c, long eventId, long attendeeId, String status) throws SQLException {
        insert(c, """
                INSERT INTO bookings (version, created_at, modified_at, booking_code, event_id,
                                      attendee_id, booking_status, total_tickets, subtotal_amount,
                                      tax_amount, total_amount, currency, booked_at, confirmed_at)
                VALUES (0, ?, ?, ?, ?, ?, ?, 1, 1500.00, 0.00, 1500.00, 'NPR', ?, ?) RETURNING id
                """, NOW, NOW, "DEMO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                eventId, attendeeId, status, NOW, NOW);
    }
}
