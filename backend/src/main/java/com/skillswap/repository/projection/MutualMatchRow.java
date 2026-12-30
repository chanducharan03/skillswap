package com.skillswap.repository.projection;

import com.skillswap.entity.enums.ProficiencyLevel;

import java.math.BigDecimal;

/**
 * Typed JPQL projection row returned by the mutual skill matching self-join query.
 */
public record MutualMatchRow(
        Long candidateId,
        String candidateName,
        String candidateBio,
        BigDecimal candidateAvgRating,
        int candidateReviewCount,
        Long theyOfferSkillId,
        String theyOfferSkillName,
        ProficiencyLevel theirProficiency,
        Long theyRequestSkillId,
        String theyRequestSkillName
) {
}
