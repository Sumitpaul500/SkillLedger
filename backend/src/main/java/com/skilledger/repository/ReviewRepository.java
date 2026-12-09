package com.skilledger.repository;

import com.skilledger.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {
    List<Review> findByTargetUserIdOrderByCreatedAtDesc(UUID targetUserId);
    Optional<Review> findBySessionIdAndReviewerId(UUID sessionId, UUID reviewerId);
    boolean existsBySessionIdAndReviewerId(UUID sessionId, UUID reviewerId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.targetUser.id = :userId")
    Double findAverageRatingByTargetUserId(@Param("userId") UUID userId);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.targetUser.id = :userId")
    Long countByTargetUserId(@Param("userId") UUID userId);
}
