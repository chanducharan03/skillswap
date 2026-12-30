package com.skillswap.dto.response;

import com.skillswap.entity.Session;

import java.time.Instant;

public record SessionResponse(
        Long id,
        Long swapRequestId,
        Instant scheduledAt,
        int durationMinutes,
        String meetingLink,
        String notes,
        Instant createdAt
) {
    public static SessionResponse from(Session session) {
        return new SessionResponse(
                session.getId(),
                session.getSwapRequest().getId(),
                session.getScheduledAt(),
                session.getDurationMinutes(),
                session.getMeetingLink(),
                session.getNotes(),
                session.getCreatedAt()
        );
    }
}
