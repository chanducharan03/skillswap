package com.skillswap.controller;

import com.skillswap.dto.request.CreateSkillRequest;
import com.skillswap.dto.request.CreateUserSkillRequest;
import com.skillswap.dto.request.UpdateUserSkillRequest;
import com.skillswap.dto.response.SkillResponse;
import com.skillswap.dto.response.UserSkillResponse;
import com.skillswap.service.SkillService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Skills", description = "Manage the canonical skill catalog and your OFFERED/REQUESTED skills.")
@SecurityRequirement(name = "bearerAuth")
public class SkillController {

    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @GetMapping("/skills")
    @Operation(summary = "List all canonical skills in the catalog")
    @ApiResponse(responseCode = "200", description = "Skills returned")
    public ResponseEntity<List<SkillResponse>> listSkills() {
        return ResponseEntity.ok(skillService.getAllSkills());
    }

    @PostMapping("/skills")
    @Operation(summary = "Add a new canonical skill to the catalog")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Skill created"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "409", description = "Skill already exists")
    })
    public ResponseEntity<SkillResponse> createSkill(@Valid @RequestBody CreateSkillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(skillService.createSkill(request));
    }

    @GetMapping("/user-skills/me")
    @Operation(summary = "List the authenticated user's OFFERED and REQUESTED skills")
    @ApiResponse(responseCode = "200", description = "User skills returned")
    public ResponseEntity<List<UserSkillResponse>> getMySkills(
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(skillService.getUserSkills(principal.getUsername()));
    }

    @PostMapping("/user-skills")
    @Operation(summary = "Add an OFFERED or REQUESTED skill with proficiency level")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User skill added"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "404", description = "Skill not found"),
            @ApiResponse(responseCode = "409", description = "Skill already added with this type")
    })
    public ResponseEntity<UserSkillResponse> addMySkill(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody CreateUserSkillRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(skillService.addUserSkill(principal.getUsername(), request));
    }

    @PutMapping("/user-skills/{id}")
    @Operation(summary = "Update proficiency level for one of your user skills")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proficiency updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "403", description = "Not the owner of this user skill"),
            @ApiResponse(responseCode = "404", description = "User skill not found")
    })
    public ResponseEntity<UserSkillResponse> updateMySkill(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserSkillRequest request
    ) {
        return ResponseEntity.ok(skillService.updateUserSkillProficiency(principal.getUsername(), id, request));
    }

    @DeleteMapping("/user-skills/{id}")
    @Operation(summary = "Remove one of your user skills")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User skill removed"),
            @ApiResponse(responseCode = "403", description = "Not the owner of this user skill"),
            @ApiResponse(responseCode = "404", description = "User skill not found")
    })
    public ResponseEntity<Void> deleteMySkill(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long id
    ) {
        skillService.deleteUserSkill(principal.getUsername(), id);
        return ResponseEntity.noContent().build();
    }
}
