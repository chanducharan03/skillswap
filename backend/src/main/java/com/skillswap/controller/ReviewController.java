package com.skillswap.controller;

import com.skillswap.dto.request.CreateReviewRequest;
import com.skillswap.dto.response.ReviewResponse;
import com.skillswap.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Reviews", description = "Submit 1-5 star feedback and view user reputation.")
@SecurityRequirement(name = "bearerAuth")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/swaps/{swapId}/reviews")
    @Operation(
            summary = "Submit a review for a COMPLETED swap",
            description = "Atomically saves the 1-5 star review and recalculates the reviewee's avg_rating."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Review saved and avg_rating updated"),
            @ApiResponse(responseCode = "400", description = "Validation error or swap is not COMPLETED"),
            @ApiResponse(responseCode = "403", description = "Caller is not a participant in this swap"),
            @ApiResponse(responseCode = "404", description = "Swap request not found"),
            @ApiResponse(responseCode = "409", description = "Review already submitted by this user for this swap")
    })
    public ResponseEntity<ReviewResponse> submitReview(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long swapId,
            @Valid @RequestBody CreateReviewRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.submitReview(principal.getUsername(), swapId, request));
    }

    @GetMapping("/users/{userId}/reviews")
    @Operation(summary = "List all reviews received by a user")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reviews returned"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<List<ReviewResponse>> getReviewsForUser(@PathVariable Long userId) {
        return ResponseEntity.ok(reviewService.getReviewsForUser(userId));
    }
}
