package com.skillswap.repository.projection;

/**
 * Typed aggregate returned when recalculating a user's average rating.
 */
public record RatingSummary(
        Double average,
        Long count
) {
}
