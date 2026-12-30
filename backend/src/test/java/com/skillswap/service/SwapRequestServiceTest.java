package com.skillswap.service;

import com.skillswap.dto.request.CreateSwapRequest;
import com.skillswap.dto.response.SwapRequestResponse;
import com.skillswap.entity.Skill;
import com.skillswap.entity.SwapRequest;
import com.skillswap.entity.User;
import com.skillswap.entity.enums.SwapStatus;
import com.skillswap.exception.ForbiddenActionException;
import com.skillswap.exception.InvalidStateTransitionException;
import com.skillswap.repository.SkillRepository;
import com.skillswap.repository.SwapRequestRepository;
import com.skillswap.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SwapRequestServiceTest {

    @Mock
    private SwapRequestRepository swapRequestRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private SwapRequestService swapRequestService;

    private User alice;
    private User bob;
    private User charlie;
    private Skill javaSkill;
    private Skill designSkill;

    @BeforeEach
    void setUp() {
        alice = user(1L, "Alice", "alice@example.com");
        bob = user(2L, "Bob", "bob@example.com");
        charlie = user(3L, "Charlie", "charlie@example.com");

        javaSkill = skill(10L, "Java", "Programming");
        designSkill = skill(20L, "Graphic Design", "Design");
    }

    @Test
    void createSwap_succeedsWithPendingStatus() {
        CreateSwapRequest request = new CreateSwapRequest(2L, 10L, 20L, "Happy to swap!");

        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);
        when(userRepository.findById(2L)).thenReturn(Optional.of(bob));
        when(skillRepository.findById(10L)).thenReturn(Optional.of(javaSkill));
        when(skillRepository.findById(20L)).thenReturn(Optional.of(designSkill));
        when(swapRequestRepository.save(any(SwapRequest.class))).thenAnswer(inv -> {
            SwapRequest saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 100L);
            return saved;
        });

        SwapRequestResponse response = swapRequestService.createSwap("alice@example.com", request);

        assertEquals(100L, response.id());
        assertEquals(SwapStatus.PENDING, response.status());
        assertEquals("Alice", response.requesterName());
        assertEquals("Bob", response.receiverName());
        verify(swapRequestRepository).save(any(SwapRequest.class));
    }

    @Test
    void createSwap_rejectsSelfSwapAndIdenticalSkills() {
        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);

        assertThrows(IllegalArgumentException.class, () ->
                swapRequestService.createSwap("alice@example.com", new CreateSwapRequest(1L, 10L, 20L, "self"))
        );
        assertThrows(IllegalArgumentException.class, () ->
                swapRequestService.createSwap("alice@example.com", new CreateSwapRequest(2L, 10L, 10L, "same"))
        );
    }

    @Test
    void receiverCanAcceptOrRejectPendingSwap() {
        SwapRequest acceptSwap = swap(100L, alice, bob, SwapStatus.PENDING);
        when(userService.getUserEntityByEmail("bob@example.com")).thenReturn(bob);
        when(swapRequestRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(acceptSwap));

        SwapRequestResponse accepted = swapRequestService.transitionStatus("bob@example.com", 100L, SwapStatus.ACCEPTED);
        assertEquals(SwapStatus.ACCEPTED, accepted.status());

        SwapRequest rejectSwap = swap(101L, alice, bob, SwapStatus.PENDING);
        when(swapRequestRepository.findByIdWithDetails(101L)).thenReturn(Optional.of(rejectSwap));

        SwapRequestResponse rejected = swapRequestService.transitionStatus("bob@example.com", 101L, SwapStatus.REJECTED);
        assertEquals(SwapStatus.REJECTED, rejected.status());
    }

    @Test
    void requesterCannotAcceptOrRejectOwnPendingSwap() {
        SwapRequest pendingSwap = swap(100L, alice, bob, SwapStatus.PENDING);
        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);
        when(swapRequestRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(pendingSwap));

        assertThrows(ForbiddenActionException.class, () ->
                swapRequestService.transitionStatus("alice@example.com", 100L, SwapStatus.ACCEPTED)
        );
        assertThrows(ForbiddenActionException.class, () ->
                swapRequestService.transitionStatus("alice@example.com", 100L, SwapStatus.REJECTED)
        );
    }

    @Test
    void requesterCanCancelPendingSwapButReceiverCannot() {
        SwapRequest pendingSwap = swap(100L, alice, bob, SwapStatus.PENDING);
        when(swapRequestRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(pendingSwap));
        when(userService.getUserEntityByEmail("bob@example.com")).thenReturn(bob);
        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);

        assertThrows(ForbiddenActionException.class, () ->
                swapRequestService.transitionStatus("bob@example.com", 100L, SwapStatus.CANCELLED)
        );

        SwapRequestResponse cancelled = swapRequestService.transitionStatus("alice@example.com", 100L, SwapStatus.CANCELLED);
        assertEquals(SwapStatus.CANCELLED, cancelled.status());
    }

    @Test
    void eitherParticipantCanCompleteOrCancelAcceptedSwap() {
        SwapRequest acceptedForComplete = swap(100L, alice, bob, SwapStatus.ACCEPTED);
        when(swapRequestRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(acceptedForComplete));
        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);

        assertEquals(
                SwapStatus.COMPLETED,
                swapRequestService.transitionStatus("alice@example.com", 100L, SwapStatus.COMPLETED).status()
        );

        SwapRequest acceptedForCancel = swap(101L, alice, bob, SwapStatus.ACCEPTED);
        when(swapRequestRepository.findByIdWithDetails(101L)).thenReturn(Optional.of(acceptedForCancel));
        when(userService.getUserEntityByEmail("bob@example.com")).thenReturn(bob);

        assertEquals(
                SwapStatus.CANCELLED,
                swapRequestService.transitionStatus("bob@example.com", 101L, SwapStatus.CANCELLED).status()
        );
    }

    @Test
    void nonParticipantCannotTransitionSwap() {
        SwapRequest pendingSwap = swap(100L, alice, bob, SwapStatus.PENDING);
        when(userService.getUserEntityByEmail("charlie@example.com")).thenReturn(charlie);
        when(swapRequestRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(pendingSwap));

        assertThrows(ForbiddenActionException.class, () ->
                swapRequestService.transitionStatus("charlie@example.com", 100L, SwapStatus.ACCEPTED)
        );
    }

    @ParameterizedTest
    @CsvSource({
            "PENDING, COMPLETED",
            "REJECTED, ACCEPTED",
            "REJECTED, COMPLETED",
            "COMPLETED, CANCELLED",
            "COMPLETED, ACCEPTED",
            "CANCELLED, ACCEPTED",
            "ACCEPTED, PENDING"
    })
    void invalidStateTransitionsThrowException(SwapStatus current, SwapStatus next) {
        SwapRequest swap = swap(100L, alice, bob, current);
        when(userService.getUserEntityByEmail("bob@example.com")).thenReturn(bob);
        when(swapRequestRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(swap));

        assertThrows(InvalidStateTransitionException.class, () ->
                swapRequestService.transitionStatus("bob@example.com", 100L, next)
        );
    }

    private User user(Long id, String name, String email) {
        User u = new User(name, email, "hashed", "bio");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private Skill skill(Long id, String name, String category) {
        Skill s = new Skill(name, category);
        ReflectionTestUtils.setField(s, "id", id);
        return s;
    }

    private SwapRequest swap(Long id, User requester, User receiver, SwapStatus status) {
        SwapRequest sr = new SwapRequest(requester, receiver, javaSkill, designSkill, "Let's swap");
        sr.setStatus(status);
        ReflectionTestUtils.setField(sr, "id", id);
        return sr;
    }
}
