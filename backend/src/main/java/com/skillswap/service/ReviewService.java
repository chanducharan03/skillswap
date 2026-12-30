package com.skillswap.service;

import com.skillswap.dto.request.CreateReviewRequest;
import com.skillswap.dto.response.ReviewResponse;
import com.skillswap.entity.Review;
import com.skillswap.entity.SwapRequest;
import com.skillswap.entity.User;
import com.skillswap.entity.enums.SwapStatus;
import com.skillswap.exception.ConflictException;
import com.skillswap.exception.ForbiddenActionException;
import com.skillswap.exception.InvalidStateTransitionException;
import com.skillswap.exception.ResourceNotFoundException;
import com.skillswap.repository.ReviewRepository;
import com.skillswap.repository.UserRepository;
import com.skillswap.repository.projection.RatingSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Handles post-swap reviews and atomically recalculates the reviewee's
 * {@code avg_rating} and {@code review_count} inside a single {@link Transactional} boundary.
 */
@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final SwapRequestService swapRequestService;
    private final UserService userService;

    public ReviewService(
            ReviewRepository reviewRepository,
            UserRepository userRepository,
            SwapRequestService swapRequestService,
            UserService userService
    ) {
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.swapRequestService = swapRequestService;
        this.userService = userService;
    }

    @Transactional
    public ReviewResponse submitReview(String reviewerEmail, Long swapId, CreateReviewRequest request) {
        User reviewer = userService.getUserEntityByEmail(reviewerEmail);
        SwapRequest swap = swapRequestService.getSwapEntityWithDetails(swapId);

        boolean isRequester = swap.getRequester().getId().equals(reviewer.getId());
        boolean isReceiver = swap.getReceiver().getId().equals(reviewer.getId());
        if (!isRequester && !isReceiver) {
            throw new ForbiddenActionException("You are not a participant in this swap request.");
        }

        if (swap.getStatus() != SwapStatus.COMPLETED) {
            throw new InvalidStateTransitionException(
                    "Reviews can only be submitted for COMPLETED swaps (current status: " + swap.getStatus() + ")."
            );
        }

        if (reviewRepository.existsBySwapRequestIdAndReviewerId(swapId, reviewer.getId())) {
            throw new ConflictException("You have already reviewed this swap.");
        }

        User reviewee = isRequester ? swap.getReceiver() : swap.getRequester();
        String comment = request.comment() == null ? null : request.comment().trim();
        Review saved = reviewRepository.saveAndFlush(
                new Review(swap, reviewer, reviewee, request.rating(), comment)
        );

        // Atomically recompute and persist aggregate rating on the reviewee row.
        RatingSummary summary = reviewRepository.calculateRatingSummary(reviewee.getId());
        BigDecimal average = (summary == null || summary.average() == null)
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(summary.average()).setScale(2, RoundingMode.HALF_UP);
        int count = (summary == null || summary.count() == null) ? 0 : summary.count().intValue();
        reviewee.updateRating(average, count);

        return ReviewResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getReviewsForUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found with id: " + userId);
        }
        return reviewRepository.findAllByRevieweeIdWithUsers(userId).stream()
                .map(ReviewResponse::from)
                .toList();
    }
}
