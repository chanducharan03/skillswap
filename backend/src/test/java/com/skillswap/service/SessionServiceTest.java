package com.skillswap.service;

import com.skillswap.dto.request.CreateSessionRequest;
import com.skillswap.dto.response.SessionResponse;
import com.skillswap.entity.Session;
import com.skillswap.entity.Skill;
import com.skillswap.entity.SwapRequest;
import com.skillswap.entity.User;
import com.skillswap.entity.enums.SwapStatus;
import com.skillswap.exception.ForbiddenActionException;
import com.skillswap.exception.InvalidStateTransitionException;
import com.skillswap.repository.SessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private SwapRequestService swapRequestService;

    @Mock
    private UserService userService;

    @InjectMocks
    private SessionService sessionService;

    private User alice;
    private User bob;
    private User charlie;
    private SwapRequest acceptedSwap;
    private Instant tomorrow;

    @BeforeEach
    void setUp() {
        alice = user(1L, "Alice", "alice@example.com");
        bob = user(2L, "Bob", "bob@example.com");
        charlie = user(3L, "Charlie", "charlie@example.com");
        tomorrow = Instant.now().plus(1, ChronoUnit.DAYS);

        acceptedSwap = new SwapRequest(
                alice, bob, new Skill("Java", "Programming"), new Skill("Design", "Design"), "Swap"
        );
        acceptedSwap.setStatus(SwapStatus.ACCEPTED);
        ReflectionTestUtils.setField(acceptedSwap, "id", 10L);
    }

    @Test
    void scheduleSession_succeedsForAcceptedSwapParticipant() {
        CreateSessionRequest request = new CreateSessionRequest(tomorrow, 60, "https://meet.example.com/room", "Agenda");
        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);
        when(swapRequestService.getSwapEntityWithDetails(10L)).thenReturn(acceptedSwap);
        when(sessionRepository.save(any(Session.class))).thenAnswer(inv -> {
            Session s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 77L);
            return s;
        });

        SessionResponse response = sessionService.scheduleSession("alice@example.com", 10L, request);

        assertEquals(77L, response.id());
        assertEquals(60, response.durationMinutes());
        assertEquals("https://meet.example.com/room", response.meetingLink());
        verify(sessionRepository).save(any(Session.class));
    }

    @Test
    void scheduleSession_rejectsNonAcceptedSwap() {
        acceptedSwap.setStatus(SwapStatus.PENDING);
        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);
        when(swapRequestService.getSwapEntityWithDetails(10L)).thenReturn(acceptedSwap);

        assertThrows(InvalidStateTransitionException.class, () ->
                sessionService.scheduleSession(
                        "alice@example.com", 10L, new CreateSessionRequest(tomorrow, 45, null, null)
                )
        );
    }

    @Test
    void scheduleSession_rejectsNonParticipant() {
        when(userService.getUserEntityByEmail("charlie@example.com")).thenReturn(charlie);
        when(swapRequestService.getSwapEntityWithDetails(10L)).thenReturn(acceptedSwap);

        assertThrows(ForbiddenActionException.class, () ->
                sessionService.scheduleSession(
                        "charlie@example.com", 10L, new CreateSessionRequest(tomorrow, 45, null, null)
                )
        );
    }

    private User user(Long id, String name, String email) {
        User u = new User(name, email, "hashed", "bio");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }
}
