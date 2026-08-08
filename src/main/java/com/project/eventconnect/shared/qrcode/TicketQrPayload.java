package com.project.eventconnect.shared.qrcode;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What actually goes inside a ticket QR.
 *
 * <p>The code used to carry the bare ticket number, so scanning it with a phone
 * produced an opaque string like {@code TKT-9F2A11C4D0B7} and nothing else.
 * This builds a short human-readable block instead, so a scan tells the person
 * holding the phone which event they are looking at:
 *
 * <pre>
 *   EventConnect Ticket
 *   Nepal Tech Summit 2026
 *   10 May 2026 11:46
 *   TKT-9F2A11C4D0B7
 * </pre>
 *
 * <p>The ticket number is deliberately the last line and keeps its {@code TKT-}
 * prefix, so {@link #extractTicketNumber} can find it again at the gate — a
 * barcode scanner in keyboard mode types the whole block, and check-in still
 * needs just the number.
 *
 * <p>One definition, used by both the emailed PDF and the in-app QR, so the two
 * codes can never drift apart.
 */
public final class TicketQrPayload {

    private static final String HEADING = "EventConnect Ticket";

    /** Locale-fixed: the payload is data, not UI, and must not vary by server locale. */
    private static final DateTimeFormatter WHEN =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.ENGLISH);

    private static final Pattern TICKET_NUMBER =
            Pattern.compile("TKT-[0-9A-Z]+", Pattern.CASE_INSENSITIVE);

    private TicketQrPayload() {
    }

    public static String build(String eventTitle, LocalDateTime startsAt, String ticketNumber) {
        StringBuilder payload = new StringBuilder(HEADING);
        if (eventTitle != null && !eventTitle.isBlank()) {
            payload.append('\n').append(eventTitle);
        }
        if (startsAt != null) {
            payload.append('\n').append(WHEN.format(startsAt));
        }
        return payload.append('\n').append(ticketNumber).toString();
    }

    /** Pulls the ticket number back out of a scanned payload, or a bare number. */
    public static Optional<String> extractTicketNumber(String scanned) {
        if (scanned == null || scanned.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = TICKET_NUMBER.matcher(scanned);
        return matcher.find() ? Optional.of(matcher.group().toUpperCase(Locale.ROOT)) : Optional.empty();
    }

    /**
     * Whether a stored value is a payload for this ticket.
     *
     * <p>Tickets issued before this change hold a random UUID in the same
     * column, which would encode into a QR that means nothing. Callers use this
     * to fall back to rebuilding the payload rather than trusting the column
     * blindly.
     */
    public static boolean describes(String storedPayload, String ticketNumber) {
        return storedPayload != null
                && ticketNumber != null
                && storedPayload.contains(ticketNumber);
    }
}
