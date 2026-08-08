package com.project.eventconnect.modules.rating.dto.projection;

/**
 * One cell of the user-item rating matrix, flattened for bulk loading.
 *
 * <p>The engine needs the whole matrix at once, so ratings are read as this
 * lightweight tuple rather than as {@code EventRating} entities — no lazy
 * proxies, no N+1 on {@code event.category} while similarities are computed.
 *
 * <p>{@code categoryId} and {@code organizerId} ride along because upcoming
 * events carry no ratings of their own; they are the bridge that lets the
 * engine transfer a neighbourhood's taste onto an event nobody has rated yet.
 * Either may be {@code null} — the join is optional on {@link
 * com.project.eventconnect.modules.event.entity.Event}.
 */
public record RatingSignal(
        Long attendeeId,
        Long eventId,
        Integer score,
        Long categoryId,
        Long organizerId
) {
}
