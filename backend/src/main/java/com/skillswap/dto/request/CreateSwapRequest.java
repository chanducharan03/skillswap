package com.skillswap.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateSwapRequest(
        @NotNull(message = "Receiver ID is required")
        Long receiverId,

        @NotNull(message = "Offered skill ID is required")
        Long offeredSkillId,

        @NotNull(message = "Requested skill ID is required")
        Long requestedSkillId,

        @Size(max = 1000, message = "Message must not exceed 1000 characters")
        String message
) {
}
