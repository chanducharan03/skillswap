package com.skillswap.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateSessionRequest(
        @NotNull(message = "Scheduled date/time is required")
        @Future(message = "Session must be scheduled in the future")
        Instant scheduledAt,

        @Min(value = 15, message = "Duration must be at least 15 minutes")
        @Max(value = 480, message = "Duration must not exceed 480 minutes")
        int durationMinutes,

        @Size(max = 500, message = "Meeting link must not exceed 500 characters")
        String meetingLink,

        @Size(max = 1000, message = "Notes must not exceed 1000 characters")
        String notes
) {
}
