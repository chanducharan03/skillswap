package com.skillswap.controller;

import com.skillswap.dto.request.CreateSwapRequest;
import com.skillswap.dto.request.UpdateSwapStatusRequest;
import com.skillswap.dto.response.SwapRequestResponse;
import com.skillswap.service.SwapRequestService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/swaps")
@Tag(name = "Swaps", description = "Create swap proposals and transition them through the state machine.")
@SecurityRequirement(name = "bearerAuth")
public class SwapRequestController {

    private final SwapRequestService swapRequestService;

    public SwapRequestController(SwapRequestService swapRequestService) {
        this.swapRequestService = swapRequestService;
    }

    @PostMapping
    @Operation(summary = "Send a new swap request")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Swap request created in PENDING status"),
            @ApiResponse(responseCode = "400", description = "Validation error or invalid self/same-skill swap"),
            @ApiResponse(responseCode = "404", description = "Receiver or skill not found")
    })
    public ResponseEntity<SwapRequestResponse> createSwap(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody CreateSwapRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(swapRequestService.createSwap(principal.getUsername(), request));
    }

    @GetMapping("/me")
    @Operation(summary = "List all sent and received swap requests for the authenticated user")
    @ApiResponse(responseCode = "200", description = "Swap requests returned")
    public ResponseEntity<List<SwapRequestResponse>> getMySwaps(
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(swapRequestService.getMySwaps(principal.getUsername()));
    }

    @PatchMapping("/{id}/status")
    @Operation(
            summary = "Transition a swap request status",
            description = "Allowed transitions: PENDING -> ACCEPTED/REJECTED (receiver), "
                    + "PENDING -> CANCELLED (requester), ACCEPTED -> COMPLETED/CANCELLED (either participant)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status updated"),
            @ApiResponse(responseCode = "400", description = "Invalid state transition"),
            @ApiResponse(responseCode = "403", description = "Caller is not permitted to perform this transition"),
            @ApiResponse(responseCode = "404", description = "Swap request not found")
    })
    public ResponseEntity<SwapRequestResponse> updateStatus(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateSwapStatusRequest request
    ) {
        return ResponseEntity.ok(
                swapRequestService.transitionStatus(principal.getUsername(), id, request.status())
        );
    }
}
