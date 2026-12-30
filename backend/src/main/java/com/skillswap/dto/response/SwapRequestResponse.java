package com.skillswap.dto.response;

import com.skillswap.entity.SwapRequest;
import com.skillswap.entity.enums.SwapStatus;

import java.time.Instant;

public record SwapRequestResponse(
        Long id,
        Long requesterId,
        String requesterName,
        Long receiverId,
        String receiverName,
        Long offeredSkillId,
        String offeredSkillName,
        Long requestedSkillId,
        String requestedSkillName,
        String message,
        SwapStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static SwapRequestResponse from(SwapRequest sr) {
        return new SwapRequestResponse(
                sr.getId(),
                sr.getRequester().getId(),
                sr.getRequester().getName(),
                sr.getReceiver().getId(),
                sr.getReceiver().getName(),
                sr.getOfferedSkill().getId(),
                sr.getOfferedSkill().getName(),
                sr.getRequestedSkill().getId(),
                sr.getRequestedSkill().getName(),
                sr.getMessage(),
                sr.getStatus(),
                sr.getCreatedAt(),
                sr.getUpdatedAt()
        );
    }
}
