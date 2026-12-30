package com.skillswap.dto.response;

import com.skillswap.entity.User;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Immutable DTO exposed by user profile endpoints (never leaks passwordHash).
 */
public record UserProfileResponse(
        Long id,
        String name,
        String email,
        String bio,
        BigDecimal avgRating,
        int reviewCount,
        Instant createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getBio(),
                user.getAvgRating(),
                user.getReviewCount(),
                user.getCreatedAt()
        );
    }
}
