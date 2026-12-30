package com.skillswap.repository;

import com.skillswap.entity.UserSkill;
import com.skillswap.entity.enums.SkillType;
import com.skillswap.repository.projection.MutualMatchRow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserSkillRepository extends JpaRepository<UserSkill, Long> {

    boolean existsByUserIdAndSkillIdAndType(Long userId, Long skillId, SkillType type);

    @Query("""
            SELECT us FROM UserSkill us
            JOIN FETCH us.skill
            WHERE us.user.id = :userId
            ORDER BY us.type ASC, us.skill.name ASC
            """)
    List<UserSkill> findAllByUserIdWithSkill(@Param("userId") Long userId);

    @Query("""
            SELECT us FROM UserSkill us
            JOIN FETCH us.user
            JOIN FETCH us.skill
            WHERE us.id = :id
            """)
    Optional<UserSkill> findByIdWithUserAndSkill(@Param("id") Long id);

    /**
     * Mutual skill matching query leveraging composite index (skill_id, type):
     * Finds every candidate user B (!= currentUserId) who:
     *   1. OFFERS a skill that A REQUESTS (candOffer.skill = myReq.skill)
     *   2. REQUESTS a skill that A OFFERS (candReq.skill = myOffer.skill)
     */
    @Query("""
            SELECT new com.skillswap.repository.projection.MutualMatchRow(
                cand.id,
                cand.name,
                cand.bio,
                cand.avgRating,
                cand.reviewCount,
                candOffer.skill.id,
                candOffer.skill.name,
                candOffer.proficiency,
                candReq.skill.id,
                candReq.skill.name
            )
            FROM UserSkill myReq
            JOIN UserSkill candOffer
                ON candOffer.skill.id = myReq.skill.id
               AND candOffer.type = com.skillswap.entity.enums.SkillType.OFFERED
            JOIN candOffer.user cand
            JOIN UserSkill myOffer
                ON myOffer.user.id = myReq.user.id
               AND myOffer.type = com.skillswap.entity.enums.SkillType.OFFERED
            JOIN UserSkill candReq
                ON candReq.user.id = cand.id
               AND candReq.skill.id = myOffer.skill.id
               AND candReq.type = com.skillswap.entity.enums.SkillType.REQUESTED
            WHERE myReq.user.id = :currentUserId
              AND myReq.type = com.skillswap.entity.enums.SkillType.REQUESTED
              AND cand.id <> :currentUserId
              AND myReq.skill.id <> myOffer.skill.id
            """)
    List<MutualMatchRow> findMutualMatches(@Param("currentUserId") Long currentUserId);
}
