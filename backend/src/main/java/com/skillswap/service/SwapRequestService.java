package com.skillswap.service;

import com.skillswap.dto.request.CreateSwapRequest;
import com.skillswap.dto.response.SwapRequestResponse;
import com.skillswap.entity.Skill;
import com.skillswap.entity.SwapRequest;
import com.skillswap.entity.User;
import com.skillswap.entity.enums.SwapStatus;
import com.skillswap.exception.ForbiddenActionException;
import com.skillswap.exception.InvalidStateTransitionException;
import com.skillswap.exception.ResourceNotFoundException;
import com.skillswap.repository.SkillRepository;
import com.skillswap.repository.SwapRequestRepository;
import com.skillswap.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages swap proposals and enforces strict state machine transitions
 * plus actor authorization rules.
 */
@Service
public class SwapRequestService {

    private final SwapRequestRepository swapRequestRepository;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final UserService userService;

    public SwapRequestService(
            SwapRequestRepository swapRequestRepository,
            UserRepository userRepository,
            SkillRepository skillRepository,
            UserService userService
    ) {
        this.swapRequestRepository = swapRequestRepository;
        this.userRepository = userRepository;
        this.skillRepository = skillRepository;
        this.userService = userService;
    }

    @Transactional
    public SwapRequestResponse createSwap(String requesterEmail, CreateSwapRequest request) {
        User requester = userService.getUserEntityByEmail(requesterEmail);
        if (requester.getId().equals(request.receiverId())) {
            throw new IllegalArgumentException("You cannot send a swap request to yourself.");
        }
        if (request.offeredSkillId().equals(request.requestedSkillId())) {
            throw new IllegalArgumentException("Offered skill and requested skill must be different.");
        }

        User receiver = userRepository.findById(request.receiverId())
                .orElseThrow(() -> new ResourceNotFoundException("Receiver not found with id: " + request.receiverId()));
        Skill offeredSkill = skillRepository.findById(request.offeredSkillId())
                .orElseThrow(() -> new ResourceNotFoundException("Offered skill not found with id: " + request.offeredSkillId()));
        Skill requestedSkill = skillRepository.findById(request.requestedSkillId())
                .orElseThrow(() -> new ResourceNotFoundException("Requested skill not found with id: " + request.requestedSkillId()));

        String message = request.message() == null ? null : request.message().trim();
        SwapRequest saved = swapRequestRepository.save(
                new SwapRequest(requester, receiver, offeredSkill, requestedSkill, message)
        );
        return SwapRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<SwapRequestResponse> getMySwaps(String email) {
        User user = userService.getUserEntityByEmail(email);
        return swapRequestRepository.findAllForUserWithDetails(user.getId()).stream()
                .map(SwapRequestResponse::from)
                .toList();
    }

    @Transactional
    public SwapRequestResponse transitionStatus(String actorEmail, Long swapId, SwapStatus nextStatus) {
        User actor = userService.getUserEntityByEmail(actorEmail);
        SwapRequest swap = getSwapEntityWithDetails(swapId);

        boolean isRequester = swap.getRequester().getId().equals(actor.getId());
        boolean isReceiver = swap.getReceiver().getId().equals(actor.getId());
        if (!isRequester && !isReceiver) {
            throw new ForbiddenActionException("You are not a participant in this swap request.");
        }

        SwapStatus current = swap.getStatus();
        if (!current.canTransitionTo(nextStatus)) {
            throw new InvalidStateTransitionException(
                    "Invalid swap status transition from " + current + " to " + nextStatus + "."
            );
        }

        validateActorForTransition(current, nextStatus, isRequester, isReceiver);
        swap.setStatus(nextStatus);
        return SwapRequestResponse.from(swap);
    }

    @Transactional(readOnly = true)
    public SwapRequest getSwapEntityWithDetails(Long swapId) {
        return swapRequestRepository.findByIdWithDetails(swapId)
                .orElseThrow(() -> new ResourceNotFoundException("Swap request not found with id: " + swapId));
    }

    private void validateActorForTransition(
            SwapStatus current,
            SwapStatus next,
            boolean isRequester,
            boolean isReceiver
    ) {
        boolean authorized = switch (next) {
            case ACCEPTED, REJECTED -> isReceiver;
            case CANCELLED -> current == SwapStatus.PENDING ? isRequester : (isRequester || isReceiver);
            case COMPLETED -> isRequester || isReceiver;
            case PENDING -> false;
        };

        if (!authorized) {
            throw new ForbiddenActionException(
                    "You are not allowed to transition this swap from " + current + " to " + next + "."
            );
        }
    }
}
