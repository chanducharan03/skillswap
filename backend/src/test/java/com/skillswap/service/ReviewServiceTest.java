package com.skillswap.service;

import com.skillswap.dto.request.CreateReviewRequest;
import com.skillswap.dto.response.ReviewResponse;
import com.skillswap.entity.Review;
import com.skillswap.entity.Skill;
import com.skillswap.entity.SwapRequest;
import com.skillswap.entity.User;
import com.skillswap.entity.enums.SwapStatus;
import com.skillswap.exception.ConflictException;
import com.skillswap.exception.ForbiddenActionException;
import com.skillswap.exception.InvalidStateTransitionException;
import com.skillswap.repository.ReviewRepository;
import com.skillswap.repository.UserRepository;
import com.skillswap.repository.projection.RatingSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SwapRequestService swapRequestService;

    @Mock
    private UserService userService;

    @InjectMocks
    private ReviewService reviewService;

    private User alice;
    private User bob;
    private User charlie;
    private SwapRequest completedSwap;

    @BeforeEach
    void setUp() {
        alice = user(1L, "Alice", "alice@example.com");
        bob = user(2L, "Bob", "bob@example.com");
        charlie = user(3L, "Charlie", "charlie@example.com");

        Skill javaSkill = new Skill("Java", "Programming");
        Skill designSkill = new Skill("Graphic Design", "Design");
        completedSwap = new SwapRequest(alice, bob, javaSkill, designSkill, "Swap");
        completedSwap.setStatus(SwapStatus.COMPLETED);
        ReflectionTestUtils.setField(completedSwap, "id", 10L);
    }

    @Test
    void submitReview_savesReviewAndRecalculatesRevieweeRatingAtomically() {
        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);
        when(swapRequestService.getSwapEntityWithDetails(10L)).thenReturn(completedSwap);
        when(reviewRepository.existsBySwapRequestIdAndReviewerId(10L, 1L)).thenReturn(false);
        when(reviewRepository.saveAndFlush(any(Review.class))).thenAnswer(inv -> {
            Review r = inv.getArgument(0);
            ReflectionTestUtils.setField(r, "id", 55L);
            return r;
        });
        when(reviewRepository.calculateRatingSummary(2L)).thenReturn(new RatingSummary(4.6667, 3L));

        ReviewResponse response = reviewService.submitReview(
                "alice@example.com", 10L, new CreateReviewRequest(5, "Awesome mentor!")
        );

        assertEquals(55L, response.id());
        assertEquals("Bob", response.revieweeName());
        assertEquals(5, response.rating());
        assertEquals(new BigDecimal("4.67"), bob.getAvgRating());
        assertEquals(3, bob.getReviewCount());
        verify(reviewRepository).saveAndFlush(any(Review.class));
        verify(reviewRepository).calculateRatingSummary(2L);
    }

    @Test
    void submitReview_rejectsDuplicateReview() {
        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);
        when(swapRequestService.getSwapEntityWithDetails(10L)).thenReturn(completedSwap);
        when(reviewRepository.existsBySwapRequestIdAndReviewerId(10L, 1L)).thenReturn(true);

        assertThrows(ConflictException.class, () ->
                reviewService.submitReview("alice@example.com", 10L, new CreateReviewRequest(4, "Again"))
        );
    }

    @Test
    void submitReview_rejectsNonCompletedSwap() {
        completedSwap.setStatus(SwapStatus.ACCEPTED);
        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);
        when(swapRequestService.getSwapEntityWithDetails(10L)).thenReturn(completedSwap);

        assertThrows(InvalidStateTransitionException.class, () ->
                reviewService.submitReview("alice@example.com", 10L, new CreateReviewRequest(5, "Too early"))
        );
    }

    @Test
    void submitReview_rejectsNonParticipant() {
        when(userService.getUserEntityByEmail("charlie@example.com")).thenReturn(charlie);
        when(swapRequestService.getSwapEntityWithDetails(10L)).thenReturn(completedSwap);

        assertThrows(ForbiddenActionException.class, () ->
                reviewService.submitReview("charlie@example.com", 10L, new CreateReviewRequest(5, "Nope"))
        );
    }

    private User user(Long id, String name, String email) {
        User u = new User(name, email, "hashed", "bio");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }
}
