package com.project.eventconnect.modules.recommendation.engine;

/** An event paired with a similarity score, used for item-item neighbourhoods. */
public record ScoredItem(Long eventId, double similarity) {
}
