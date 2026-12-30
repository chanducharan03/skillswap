package com.skillswap.repository;

import com.skillswap.entity.Review;
import com.skillswap.repository.projection.RatingSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsBySwapRequestIdAndReviewerId(Long swapRequestId, Long reviewerId);

    @Query("""
            SELECT r FROM Review r
            JOIN FETCH r.reviewer
            JOIN FETCH r.reviewee
            WHERE r.reviewee.id = :revieweeId
            ORDER BY r.createdAt DESC
            """)
    List<Review> findAllByRevieweeIdWithUsers(@Param("revieweeId") Long revieweeId);

    @Query("""
            SELECT new com.skillswap.repository.projection.RatingSummary(
                AVG(r.rating),
                COUNT(r)
            )
            FROM Review r
            WHERE r.reviewee.id = :revieweeId
            """)
    RatingSummary calculateRatingSummary(@Param("revieweeId") Long revieweeId);
}
