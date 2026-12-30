package com.skillswap.service;

import com.skillswap.dto.request.CreateSessionRequest;
import com.skillswap.dto.response.SessionResponse;
import com.skillswap.entity.Session;
import com.skillswap.entity.SwapRequest;
import com.skillswap.entity.User;
import com.skillswap.entity.enums.SwapStatus;
import com.skillswap.exception.ForbiddenActionException;
import com.skillswap.exception.InvalidStateTransitionException;
import com.skillswap.repository.SessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Handles scheduling and listing live sessions for accepted swap requests.
 */
@Service
public class SessionService {

    private final SessionRepository sessionRepository;
    private final SwapRequestService swapRequestService;
    private final UserService userService;

    public SessionService(
            SessionRepository sessionRepository,
            SwapRequestService swapRequestService,
            UserService userService
    ) {
        this.sessionRepository = sessionRepository;
        this.swapRequestService = swapRequestService;
        this.userService = userService;
    }

    @Transactional
    public SessionResponse scheduleSession(String actorEmail, Long swapId, CreateSessionRequest request) {
        User actor = userService.getUserEntityByEmail(actorEmail);
        SwapRequest swap = swapRequestService.getSwapEntityWithDetails(swapId);
        ensureParticipant(swap, actor);

        if (swap.getStatus() != SwapStatus.ACCEPTED) {
            throw new InvalidStateTransitionException(
                    "Sessions can only be scheduled for ACCEPTED swaps (current status: " + swap.getStatus() + ")."
            );
        }

        Session saved = sessionRepository.save(new Session(
                swap,
                request.scheduledAt(),
                request.durationMinutes(),
                request.meetingLink() == null ? null : request.meetingLink().trim(),
                request.notes() == null ? null : request.notes().trim()
        ));
        return SessionResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> getSessionsForSwap(String actorEmail, Long swapId) {
        User actor = userService.getUserEntityByEmail(actorEmail);
        SwapRequest swap = swapRequestService.getSwapEntityWithDetails(swapId);
        ensureParticipant(swap, actor);

        return sessionRepository.findBySwapRequestIdOrderByScheduledAtAsc(swapId).stream()
                .map(SessionResponse::from)
                .toList();
    }

    private void ensureParticipant(SwapRequest swap, User actor) {
        boolean isRequester = swap.getRequester().getId().equals(actor.getId());
        boolean isReceiver = swap.getReceiver().getId().equals(actor.getId());
        if (!isRequester && !isReceiver) {
            throw new ForbiddenActionException("You are not a participant in this swap request.");
        }
    }
}
