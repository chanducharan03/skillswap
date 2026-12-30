package com.skillswap.dto.response;

import com.skillswap.entity.enums.ProficiencyLevel;

import java.math.BigDecimal;
import java.util.List;

/**
 * Ranked mutual skill match candidate returned by {@code GET /api/matches}.
 */
public record MatchResponse(
        Long candidateId,
        String candidateName,
        String candidateBio,
        BigDecimal avgRating,
        int reviewCount,
        double score,
        ScoreBreakdown scoreBreakdown,
        Long theyOfferSkillId,
        String theyOfferSkillName,
        ProficiencyLevel theirProficiency,
        Long theyRequestSkillId,
        String theyRequestSkillName,
        List<MatchedSkillPair> matchedPairs
) {
    public record ScoreBreakdown(
            double baseMatch,
            double ratingBonus,
            double proficiencyBonus
    ) {
    }

    public record MatchedSkillPair(
            Long theyOfferSkillId,
            String theyOfferSkillName,
            ProficiencyLevel theirProficiency,
            Long theyRequestSkillId,
            String theyRequestSkillName
    ) {
    }
}
