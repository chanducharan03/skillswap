package com.skillswap.service;

import com.skillswap.dto.response.MatchResponse;
import com.skillswap.entity.User;
import com.skillswap.entity.enums.ProficiencyLevel;
import com.skillswap.repository.UserSkillRepository;
import com.skillswap.repository.projection.MutualMatchRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    @Mock
    private UserSkillRepository userSkillRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private MatchingService matchingService;

    private User alice;

    @BeforeEach
    void setUp() {
        alice = new User("Alice", "alice@example.com", "hashed", "Java dev");
        ReflectionTestUtils.setField(alice, "id", 1L);
    }

    @Test
    void findRankedMatches_ranksByBasePlusRatingPlusProficiency() {
        // Bob: base 50 + (4.5 * 10 = 45) + EXPERT (30) = 125.0
        MutualMatchRow bob = row(2L, "Bob", "4.50", 8, 20L, "Graphic Design", ProficiencyLevel.EXPERT, 10L, "Java");
        // Carol: base 50 + (4.8 * 10 = 48) + BEGINNER (10) = 108.0
        MutualMatchRow carol = row(3L, "Carol", "4.80", 12, 20L, "Graphic Design", ProficiencyLevel.BEGINNER, 10L, "Java");
        // Dan: base 50 + (4.0 * 10 = 40) + INTERMEDIATE (20) = 110.0
        MutualMatchRow dan = row(4L, "Dan", "4.00", 5, 20L, "Graphic Design", ProficiencyLevel.INTERMEDIATE, 10L, "Java");

        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);
        when(userSkillRepository.findMutualMatches(1L)).thenReturn(List.of(carol, dan, bob));

        List<MatchResponse> results = matchingService.findRankedMatches("alice@example.com");

        assertEquals(3, results.size());
        assertEquals("Bob", results.get(0).candidateName());
        assertEquals(125.0, results.get(0).score());
        assertEquals(50.0, results.get(0).scoreBreakdown().baseMatch());
        assertEquals(45.0, results.get(0).scoreBreakdown().ratingBonus());
        assertEquals(30.0, results.get(0).scoreBreakdown().proficiencyBonus());

        assertEquals("Dan", results.get(1).candidateName());
        assertEquals(110.0, results.get(1).score());

        assertEquals("Carol", results.get(2).candidateName());
        assertEquals(108.0, results.get(2).score());

        verify(userSkillRepository).findMutualMatches(1L);
    }

    @Test
    void findRankedMatches_deduplicatesCandidateAndKeepsHighestProficiencyPair() {
        MutualMatchRow bobBeginner = row(
                2L, "Bob", "4.00", 2, 20L, "Graphic Design", ProficiencyLevel.BEGINNER, 10L, "Java"
        );
        MutualMatchRow bobExpert = row(
                2L, "Bob", "4.00", 2, 30L, "UI/UX", ProficiencyLevel.EXPERT, 10L, "Java"
        );

        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);
        when(userSkillRepository.findMutualMatches(1L)).thenReturn(List.of(bobBeginner, bobExpert));

        List<MatchResponse> results = matchingService.findRankedMatches("alice@example.com");

        assertEquals(1, results.size());
        MatchResponse bobMatch = results.get(0);
        assertEquals("UI/UX", bobMatch.theyOfferSkillName());
        assertEquals(ProficiencyLevel.EXPERT, bobMatch.theirProficiency());
        assertEquals(120.0, bobMatch.score());
        assertEquals(2, bobMatch.matchedPairs().size());
    }

    @Test
    void findRankedMatches_tieBreaksByRatingDescThenNameAsc() {
        // Both score 110.0:
        // Aaron: 50 + (4.0 * 10 = 40) + INTERMEDIATE (20) = 110.0
        // Zara:  50 + (5.0 * 10 = 50) + BEGINNER (10) = 110.0
        // Ben:   50 + (4.0 * 10 = 40) + INTERMEDIATE (20) = 110.0
        MutualMatchRow ben = row(5L, "Ben", "4.00", 3, 20L, "Design", ProficiencyLevel.INTERMEDIATE, 10L, "Java");
        MutualMatchRow aaron = row(4L, "Aaron", "4.00", 3, 20L, "Design", ProficiencyLevel.INTERMEDIATE, 10L, "Java");
        MutualMatchRow zara = row(3L, "Zara", "5.00", 9, 20L, "Design", ProficiencyLevel.BEGINNER, 10L, "Java");

        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);
        when(userSkillRepository.findMutualMatches(1L)).thenReturn(List.of(ben, aaron, zara));

        List<MatchResponse> results = matchingService.findRankedMatches("alice@example.com");

        assertEquals(List.of("Zara", "Aaron", "Ben"), results.stream().map(MatchResponse::candidateName).toList());
    }

    @Test
    void findRankedMatches_returnsEmptyListWhenNoMatchesFound() {
        when(userService.getUserEntityByEmail("alice@example.com")).thenReturn(alice);
        when(userSkillRepository.findMutualMatches(1L)).thenReturn(List.of());

        List<MatchResponse> results = matchingService.findRankedMatches("alice@example.com");

        assertTrue(results.isEmpty());
    }

    private MutualMatchRow row(
            Long candidateId,
            String candidateName,
            String avgRating,
            int reviewCount,
            Long offerSkillId,
            String offerSkillName,
            ProficiencyLevel proficiency,
            Long requestSkillId,
            String requestSkillName
    ) {
        return new MutualMatchRow(
                candidateId,
                candidateName,
                "Bio for " + candidateName,
                new BigDecimal(avgRating),
                reviewCount,
                offerSkillId,
                offerSkillName,
                proficiency,
                requestSkillId,
                requestSkillName
        );
    }
}
