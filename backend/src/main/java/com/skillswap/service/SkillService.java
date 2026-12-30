package com.skillswap.service;

import com.skillswap.dto.request.CreateSkillRequest;
import com.skillswap.dto.request.CreateUserSkillRequest;
import com.skillswap.dto.request.UpdateUserSkillRequest;
import com.skillswap.dto.response.SkillResponse;
import com.skillswap.dto.response.UserSkillResponse;
import com.skillswap.entity.Skill;
import com.skillswap.entity.User;
import com.skillswap.entity.UserSkill;
import com.skillswap.exception.ConflictException;
import com.skillswap.exception.ForbiddenActionException;
import com.skillswap.exception.ResourceNotFoundException;
import com.skillswap.repository.SkillRepository;
import com.skillswap.repository.UserSkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages the canonical skill catalog and each user's OFFERED / REQUESTED skills.
 */
@Service
public class SkillService {

    private final SkillRepository skillRepository;
    private final UserSkillRepository userSkillRepository;
    private final UserService userService;

    public SkillService(
            SkillRepository skillRepository,
            UserSkillRepository userSkillRepository,
            UserService userService
    ) {
        this.skillRepository = skillRepository;
        this.userSkillRepository = userSkillRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<SkillResponse> getAllSkills() {
        return skillRepository.findAllByOrderByNameAsc().stream()
                .map(SkillResponse::from)
                .toList();
    }

    @Transactional
    public SkillResponse createSkill(CreateSkillRequest request) {
        String name = request.name().trim();
        if (skillRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Skill already exists: " + name);
        }
        Skill saved = skillRepository.save(new Skill(name, request.category().trim()));
        return SkillResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<UserSkillResponse> getUserSkills(String email) {
        User user = userService.getUserEntityByEmail(email);
        return userSkillRepository.findAllByUserIdWithSkill(user.getId()).stream()
                .map(UserSkillResponse::from)
                .toList();
    }

    @Transactional
    public UserSkillResponse addUserSkill(String email, CreateUserSkillRequest request) {
        User user = userService.getUserEntityByEmail(email);
        Skill skill = skillRepository.findById(request.skillId())
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found with id: " + request.skillId()));

        if (userSkillRepository.existsByUserIdAndSkillIdAndType(user.getId(), skill.getId(), request.type())) {
            throw new ConflictException(
                    "You already listed '" + skill.getName() + "' as " + request.type() + "."
            );
        }

        UserSkill saved = userSkillRepository.save(
                new UserSkill(user, skill, request.type(), request.proficiency())
        );
        return UserSkillResponse.from(saved);
    }

    @Transactional
    public UserSkillResponse updateUserSkillProficiency(
            String email,
            Long userSkillId,
            UpdateUserSkillRequest request
    ) {
        User user = userService.getUserEntityByEmail(email);
        UserSkill userSkill = userSkillRepository.findByIdWithUserAndSkill(userSkillId)
                .orElseThrow(() -> new ResourceNotFoundException("User skill not found with id: " + userSkillId));

        ensureOwner(userSkill, user);
        userSkill.setProficiency(request.proficiency());
        return UserSkillResponse.from(userSkill);
    }

    @Transactional
    public void deleteUserSkill(String email, Long userSkillId) {
        User user = userService.getUserEntityByEmail(email);
        UserSkill userSkill = userSkillRepository.findByIdWithUserAndSkill(userSkillId)
                .orElseThrow(() -> new ResourceNotFoundException("User skill not found with id: " + userSkillId));

        ensureOwner(userSkill, user);
        userSkillRepository.delete(userSkill);
    }

    private void ensureOwner(UserSkill userSkill, User actor) {
        if (!userSkill.getUser().getId().equals(actor.getId())) {
            throw new ForbiddenActionException("You can only modify your own skills.");
        }
    }
}
