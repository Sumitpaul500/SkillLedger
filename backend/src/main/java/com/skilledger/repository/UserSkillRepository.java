package com.skilledger.repository;

import com.skilledger.model.UserSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserSkillRepository extends JpaRepository<UserSkill, UUID> {
    List<UserSkill> findByUserId(UUID userId);
    List<UserSkill> findByUserIdAndSkillType(UUID userId, UserSkill.SkillType skillType);
    Optional<UserSkill> findByUserIdAndSkillIdAndSkillType(UUID userId, UUID skillId, UserSkill.SkillType skillType);

    @Query("SELECT us FROM UserSkill us JOIN FETCH us.user u JOIN FETCH us.skill s WHERE us.skillType = 'TEACH' AND s.id = :skillId")
    List<UserSkill> findMentorsTeachingSkill(@Param("skillId") UUID skillId);

    @Query("SELECT us FROM UserSkill us JOIN FETCH us.user u JOIN FETCH us.skill s WHERE us.skillType = 'TEACH'")
    List<UserSkill> findAllTeachingSkills();
}
