package com.skillswap.dto.request;

import com.skillswap.entity.enums.ProficiencyLevel;
import jakarta.validation.constraints.NotNull;

public record UpdateUserSkillRequest(
        @NotNull(message = "Proficiency level is required")
        ProficiencyLevel proficiency
) {
}
