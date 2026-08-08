package com.project.eventconnect.modules.recommendation.engine;

/**
 * An event the engine is being asked to score.
 *
 * <p>Category and organizer travel with the id because candidates are usually
 * upcoming events that carry no ratings at all — they are absent from
 * {@link RatingMatrix}, so their metadata cannot be looked up there. That
 * metadata is the only bridge by which a neighbourhood's taste can reach an
 * event nobody has rated yet.
 */
public record CandidateEvent(Long eventId, Long categoryId, Long organizerId) {
}
