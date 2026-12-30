package com.skillswap.dto.request;

import com.skillswap.entity.enums.SwapStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateSwapStatusRequest(
        @NotNull(message = "Target status is required")
        SwapStatus status
) {
}
