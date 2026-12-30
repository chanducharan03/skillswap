package com.skillswap.service;

import com.skillswap.dto.response.MatchResponse;
import com.skillswap.dto.response.MatchResponse.MatchedSkillPair;
import com.skillswap.dto.response.MatchResponse.ScoreBreakdown;
import com.skillswap.entity.User;
import com.skillswap.repository.UserSkillRepository;
import com.skillswap.repository.projection.MutualMatchRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Ranks mutual skill matches returned by the indexed self-join query using Java Streams.
 *
 * <p>Scoring formula:
 * <pre>
 *   total = 50 (exact mutual match) + (avgRating * 10) + proficiencyBonus
 * </pre>
 * where {@code EXPERT = 30}, {@code INTERMEDIATE = 20}, {@code BEGINNER = 10}.
 */
@Service
public class MatchingService {

    public static final double MUTUAL_MATCH_BASE_SCORE = 50.0;
    public static final double RATING_MULTIPLIER = 10.0;

    private final UserSkillRepository userSkillRepository;
    private final UserService userService;

    public MatchingService(UserSkillRepository userSkillRepository, UserService userService) {
        this.userSkillRepository = userSkillRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> findRankedMatches(String email) {
        User currentUser = userService.getUserEntityByEmail(email);
        List<MutualMatchRow> rawRows = userSkillRepository.findMutualMatches(currentUser.getId());

        if (rawRows.isEmpty()) {
            return List.of();
        }

        return rawRows.stream()
                .collect(Collectors.groupingBy(MutualMatchRow::candidateId))
                .values().stream()
                .map(this::buildBestMatchForCandidate)
                .sorted(Comparator
                        .comparingDouble(MatchResponse::score).reversed()
                        .thenComparing(MatchResponse::avgRating, Comparator.reverseOrder())
                        .thenComparing(MatchResponse::candidateName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private MatchResponse buildBestMatchForCandidate(List<MutualMatchRow> rows) {
        // Pick the pair where the candidate offers the highest proficiency level.
        MutualMatchRow best = rows.stream()
                .max(Comparator
                        .comparingInt((MutualMatchRow r) -> r.theirProficiency().bonusScore())
                        .thenComparing(MutualMatchRow::theyOfferSkillName, String.CASE_INSENSITIVE_ORDER))
                .orElseThrow();

        BigDecimal avgRating = best.candidateAvgRating() == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : best.candidateAvgRating().setScale(2, RoundingMode.HALF_UP);

        double ratingBonus = roundTwoDecimals(avgRating.doubleValue() * RATING_MULTIPLIER);
        double proficiencyBonus = best.theirProficiency().bonusScore();
        double totalScore = roundTwoDecimals(MUTUAL_MATCH_BASE_SCORE + ratingBonus + proficiencyBonus);

        List<MatchedSkillPair> pairs = rows.stream()
                .map(r -> new MatchedSkillPair(
                        r.theyOfferSkillId(),
                        r.theyOfferSkillName(),
                        r.theirProficiency(),
                        r.theyRequestSkillId(),
                        r.theyRequestSkillName()
                ))
                .distinct()
                .sorted(Comparator
                        .comparingInt((MatchedSkillPair p) -> p.theirProficiency().bonusScore()).reversed()
                        .thenComparing(MatchedSkillPair::theyOfferSkillName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        return new MatchResponse(
                best.candidateId(),
                best.candidateName(),
                best.candidateBio(),
                avgRating,
                best.candidateReviewCount(),
                totalScore,
                new ScoreBreakdown(MUTUAL_MATCH_BASE_SCORE, ratingBonus, proficiencyBonus),
                best.theyOfferSkillId(),
                best.theyOfferSkillName(),
                best.theirProficiency(),
                best.theyRequestSkillId(),
                best.theyRequestSkillName(),
                pairs
        );
    }

    private double roundTwoDecimals(double value) {
        return BigDecimal.valueOf(value)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
