package com.skilledger.repository;

import com.skilledger.model.MentorSlotReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MentorSlotReservationRepository extends JpaRepository<MentorSlotReservation, UUID> {

    Optional<MentorSlotReservation> findByMentorIdAndTimeSlotStartAndTimeSlotEnd(
            UUID mentorId, Instant timeSlotStart, Instant timeSlotEnd);

    @Query("SELECT r FROM MentorSlotReservation r " +
           "WHERE r.mentor.id = :mentorId " +
           "AND r.status IN ('CONFIRMED', 'PENDING') " +
           "AND r.timeSlotStart < :requestedEnd " +
           "AND r.timeSlotEnd > :requestedStart")
    List<MentorSlotReservation> findOverlappingReservations(
            @Param("mentorId") UUID mentorId,
            @Param("requestedStart") Instant requestedStart,
            @Param("requestedEnd") Instant requestedEnd);

    List<MentorSlotReservation> findByMentorId(UUID mentorId);
    Optional<MentorSlotReservation> findBySessionId(UUID sessionId);
    List<MentorSlotReservation> findAllBySessionId(UUID sessionId);
}
