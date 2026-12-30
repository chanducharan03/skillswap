package com.skillswap.dto.response;

import com.skillswap.entity.UserSkill;
import com.skillswap.entity.enums.ProficiencyLevel;
import com.skillswap.entity.enums.SkillType;

import java.time.Instant;

public record UserSkillResponse(
        Long id,
        Long skillId,
        String skillName,
        String skillCategory,
        SkillType type,
        ProficiencyLevel proficiency,
        Instant createdAt
) {
    public static UserSkillResponse from(UserSkill userSkill) {
        return new UserSkillResponse(
                userSkill.getId(),
                userSkill.getSkill().getId(),
                userSkill.getSkill().getName(),
                userSkill.getSkill().getCategory(),
                userSkill.getType(),
                userSkill.getProficiency(),
                userSkill.getCreatedAt()
        );
    }
}
