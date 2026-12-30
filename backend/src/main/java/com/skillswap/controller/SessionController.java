package com.skillswap.controller;

import com.skillswap.dto.request.CreateSessionRequest;
import com.skillswap.dto.response.SessionResponse;
import com.skillswap.service.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/swaps/{swapId}/sessions")
@Tag(name = "Sessions", description = "Schedule and view sessions for accepted swap requests.")
@SecurityRequirement(name = "bearerAuth")
public class SessionController {

    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping
    @Operation(summary = "Schedule a session for an ACCEPTED swap")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Session scheduled"),
            @ApiResponse(responseCode = "400", description = "Validation error or swap is not ACCEPTED"),
            @ApiResponse(responseCode = "403", description = "Caller is not a participant in this swap"),
            @ApiResponse(responseCode = "404", description = "Swap request not found")
    })
    public ResponseEntity<SessionResponse> scheduleSession(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long swapId,
            @Valid @RequestBody CreateSessionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sessionService.scheduleSession(principal.getUsername(), swapId, request));
    }

    @GetMapping
    @Operation(summary = "List scheduled sessions for a swap")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sessions returned"),
            @ApiResponse(responseCode = "403", description = "Caller is not a participant in this swap"),
            @ApiResponse(responseCode = "404", description = "Swap request not found")
    })
    public ResponseEntity<List<SessionResponse>> getSessions(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long swapId
    ) {
        return ResponseEntity.ok(sessionService.getSessionsForSwap(principal.getUsername(), swapId));
    }
}
