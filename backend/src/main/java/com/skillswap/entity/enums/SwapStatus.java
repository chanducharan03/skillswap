package com.skillswap.entity.enums;

/**
 * Lifecycle state machine for a {@code SwapRequest}.
 */
public enum SwapStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    COMPLETED,
    CANCELLED;

    /**
     * Validates allowed transitions using an exhaustive Java 21 switch expression.
     */
    public boolean canTransitionTo(SwapStatus next) {
        if (next == null) {
            return false;
        }
        return switch (this) {
            case PENDING -> next == ACCEPTED || next == REJECTED || next == CANCELLED;
            case ACCEPTED -> next == COMPLETED || next == CANCELLED;
            case REJECTED, COMPLETED, CANCELLED -> false;
        };
    }
}
