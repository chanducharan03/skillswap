package com.skillswap.controller;

import com.skillswap.dto.response.MatchResponse;
import com.skillswap.service.MatchingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
@Tag(name = "Matching", description = "Discover ranked mutual skill exchange matches.")
@SecurityRequirement(name = "bearerAuth")
public class MatchController {

    private final MatchingService matchingService;

    public MatchController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @GetMapping
    @Operation(
            summary = "Find ranked mutual matches for the authenticated user",
            description = "Returns users who offer a skill you request AND request a skill you offer, "
                    + "ranked by weighted score = 50 + (avgRating * 10) + proficiencyBonus."
    )
    @ApiResponse(responseCode = "200", description = "Ranked mutual matches returned")
    public ResponseEntity<List<MatchResponse>> getMatches(@AuthenticationPrincipal UserDetails principal) {
        return ResponseEntity.ok(matchingService.findRankedMatches(principal.getUsername()));
    }
}
