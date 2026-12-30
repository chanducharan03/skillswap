package com.skillswap.repository;

import com.skillswap.entity.SwapRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SwapRequestRepository extends JpaRepository<SwapRequest, Long> {

    @Query("""
            SELECT sr FROM SwapRequest sr
            JOIN FETCH sr.requester
            JOIN FETCH sr.receiver
            JOIN FETCH sr.offeredSkill
            JOIN FETCH sr.requestedSkill
            WHERE sr.id = :id
            """)
    Optional<SwapRequest> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT sr FROM SwapRequest sr
            JOIN FETCH sr.requester
            JOIN FETCH sr.receiver
            JOIN FETCH sr.offeredSkill
            JOIN FETCH sr.requestedSkill
            WHERE sr.requester.id = :userId OR sr.receiver.id = :userId
            ORDER BY sr.createdAt DESC
            """)
    List<SwapRequest> findAllForUserWithDetails(@Param("userId") Long userId);
}
