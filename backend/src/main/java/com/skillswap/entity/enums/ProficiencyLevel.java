package com.skillswap.entity.enums;

/**
 * Represents a user's self-reported proficiency for an offered or requested skill.
 */
public enum ProficiencyLevel {
    BEGINNER,
    INTERMEDIATE,
    EXPERT;

    /**
     * Weighted bonus used by the mutual matching ranking algorithm.
     */
    public int bonusScore() {
        return switch (this) {
            case EXPERT -> 30;
            case INTERMEDIATE -> 20;
            case BEGINNER -> 10;
        };
    }
}
