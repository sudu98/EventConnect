package com.project.eventconnect.modules.recommendation.engine;

/** One member of a user's neighbourhood, with how strongly their taste agrees. */
public record Neighbour(Long userId, double similarity) {
}
