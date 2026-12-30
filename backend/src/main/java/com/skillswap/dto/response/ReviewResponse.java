package com.skillswap.dto.response;

import com.skillswap.entity.Review;

import java.time.Instant;

public record ReviewResponse(
        Long id,
        Long swapRequestId,
        Long reviewerId,
        String reviewerName,
        Long revieweeId,
        String revieweeName,
        int rating,
        String comment,
        Instant createdAt
) {
    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getSwapRequest().getId(),
                review.getReviewer().getId(),
                review.getReviewer().getName(),
                review.getReviewee().getId(),
                review.getReviewee().getName(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt()
        );
    }
}
