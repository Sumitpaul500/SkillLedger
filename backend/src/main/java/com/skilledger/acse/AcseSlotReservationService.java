package com.skilledger.acse;

import com.skilledger.exception.SlotConflictException;
import com.skilledger.model.MentorSlotReservation;
import com.skilledger.model.User;
import com.skilledger.repository.MentorSlotReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * ACSE Slot Reservation Service
 *
 * Provides two-layer concurrency protection:
 * 1. OVERLAP DETECTION - Range query under SERIALIZABLE isolation detects partial overlaps
 * 2. UNIQUE CONSTRAINT - Database-level UNIQUE(mentor_id, start_time, end_time) prevents exact duplicates
 *
 * Both layers together ensure zero slot double-booking even under concurrent load.
 */
@Service
public class AcseSlotReservationService {

    private static final Logger log = LoggerFactory.getLogger(AcseSlotReservationService.class);

    private final MentorSlotReservationRepository slotRepository;

    public AcseSlotReservationService(MentorSlotReservationRepository slotRepository) {
        this.slotRepository = slotRepository;
    }

    /**
     * Attempts to reserve a time slot for a mentor.
     *
     * Uses SERIALIZABLE isolation to detect range overlaps before insertion.
     * The database UNIQUE constraint then prevents any exact-duplicate race condition
     * that SERIALIZABLE might miss due to phantom reads.
     *
     * @throws SlotConflictException if the slot is unavailable (overlapping or exact match)
     */
    @Transactional(isolation = Isolation.SERIALIZABLE, rollbackFor = Exception.class)
    public MentorSlotReservation reserveSlot(User mentor, Instant slotStart, Instant slotEnd, UUID sessionId) {
        log.debug("ACSE: Attempting slot reservation for mentor={}, start={}, end={}", mentor.getId(), slotStart, slotEnd);

        // Layer 1: Range overlap check under serializable isolation
        List<MentorSlotReservation> overlapping = slotRepository.findOverlappingReservations(
                mentor.getId(), slotStart, slotEnd);

        if (!overlapping.isEmpty()) {
            log.warn("ACSE: Overlap conflict detected for mentor={} at slot [{}, {}]", mentor.getId(), slotStart, slotEnd);
            throw new SlotConflictException(
                    "Slot overlap detected: mentor already has a booking that overlaps with the requested time.",
                    mentor.getId().toString(), slotStart.toString(), slotEnd.toString()
            );
        }

        // Layer 2: Insert (database UNIQUE constraint catches any concurrent exact-match race)
        try {
            MentorSlotReservation reservation = new MentorSlotReservation(
                    mentor, slotStart, slotEnd, MentorSlotReservation.SlotStatus.CONFIRMED);
            reservation.setSessionId(sessionId);
            MentorSlotReservation saved = slotRepository.save(reservation);
            slotRepository.flush(); // Force constraint evaluation before outer transaction commits
            log.info("ACSE: Slot reserved successfully for mentor={}, slot=[{}, {}]", mentor.getId(), slotStart, slotEnd);
            return saved;
        } catch (DataIntegrityViolationException e) {
            log.warn("ACSE: Exact duplicate constraint violation for mentor={} at [{}, {}]", mentor.getId(), slotStart, slotEnd);
            throw new SlotConflictException(
                    "Exact slot conflict: another booking was just confirmed for this mentor at the same time.",
                    mentor.getId().toString(), slotStart.toString(), slotEnd.toString()
            );
        }
    }

    /**
     * Releases a mentor's slot reservation — called on session cancellation or booking failure.
     */
    @Transactional(rollbackFor = Exception.class)
    public void releaseSlot(UUID sessionId) {
        List<MentorSlotReservation> slots = slotRepository.findAllBySessionId(sessionId);
        for (MentorSlotReservation slot : slots) {
            if (slot.getStatus() != MentorSlotReservation.SlotStatus.RELEASED) {
                slot.setStatus(MentorSlotReservation.SlotStatus.RELEASED);
                slotRepository.save(slot);
                log.info("ACSE: Slot released for session={}", sessionId);
            }
        }
    }
}
