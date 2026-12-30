package com.skillswap.dto.request;

import com.skillswap.entity.enums.ProficiencyLevel;
import com.skillswap.entity.enums.SkillType;
import jakarta.validation.constraints.NotNull;

public record CreateUserSkillRequest(
        @NotNull(message = "Skill ID is required")
        Long skillId,

        @NotNull(message = "Skill type (OFFERED or REQUESTED) is required")
        SkillType type,

        @NotNull(message = "Proficiency level is required")
        ProficiencyLevel proficiency
) {
}
