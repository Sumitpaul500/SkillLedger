package com.skilledger.repository;

import com.skilledger.model.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SessionRepository extends JpaRepository<Session, UUID> {
    Optional<Session> findByBookingReference(String bookingReference);
    List<Session> findByLearnerId(UUID learnerId);
    List<Session> findByMentorId(UUID mentorId);

    @Query("SELECT s FROM Session s WHERE s.learner.id = :userId OR s.mentor.id = :userId ORDER BY s.createdAt DESC")
    List<Session> findAllByUser(@Param("userId") UUID userId);

    @Query("SELECT s FROM Session s WHERE (s.learner.id = :userId OR s.mentor.id = :userId) AND s.status = :status ORDER BY s.startTime ASC")
    List<Session> findByUserAndStatus(@Param("userId") UUID userId, @Param("status") Session.SessionStatus status);

    List<Session> findByMentorIdAndStatusOrderByStartTimeAsc(UUID mentorId, Session.SessionStatus status);

    @Query("SELECT s FROM Session s WHERE s.learner.id = :learnerId AND s.status IN ('PENDING', 'ACCEPTED', 'CONFIRMED', 'RESCHEDULE_REQUESTED', 'IN_PROGRESS') AND s.startTime < :endTime AND s.endTime > :startTime")
    List<Session> findOverlappingLearnerSessions(@Param("learnerId") UUID learnerId, @Param("startTime") java.time.Instant startTime, @Param("endTime") java.time.Instant endTime);

    @Query("SELECT s FROM Session s WHERE s.status IN :statuses")
    List<Session> findByStatusIn(@Param("statuses") List<Session.SessionStatus> statuses);

    @Query("SELECT s FROM Session s WHERE s.status IN ('PENDING', 'RESCHEDULE_REQUESTED') AND s.startTime < :now")
    List<Session> findExpiredRequests(@Param("now") java.time.Instant now);

    @Query("SELECT s FROM Session s WHERE s.mentor.id = :mentorId AND s.status IN ('CONFIRMED', 'ACCEPTED', 'IN_PROGRESS') AND s.startTime >= :dayStart AND s.startTime < :dayEnd")
    List<Session> findConfirmedMentorSessionsBetween(@Param("mentorId") UUID mentorId, @Param("dayStart") java.time.Instant dayStart, @Param("dayEnd") java.time.Instant dayEnd);
}
