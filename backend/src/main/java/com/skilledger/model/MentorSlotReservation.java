package com.skilledger.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "mentor_slot_reservations", uniqueConstraints = {
    @UniqueConstraint(name = "uq_mentor_exact_slot", columnNames = {"mentor_id", "time_slot_start", "time_slot_end"})
}, indexes = {
    @Index(name = "idx_mentor_time_range", columnList = "mentor_id, time_slot_start, time_slot_end")
})
public class MentorSlotReservation {

    public enum SlotStatus {
        PENDING,
        CONFIRMED,
        RELEASED,
        CANCELLED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mentor_id", nullable = false)
    private User mentor;

    @Column(name = "session_id")
    private UUID sessionId;

    @Column(name = "time_slot_start", nullable = false)
    private Instant timeSlotStart;

    @Column(name = "time_slot_end", nullable = false)
    private Instant timeSlotEnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private SlotStatus status = SlotStatus.CONFIRMED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public MentorSlotReservation() {}

    public MentorSlotReservation(User mentor, Instant timeSlotStart, Instant timeSlotEnd, SlotStatus status) {
        this.mentor = mentor;
        this.timeSlotStart = timeSlotStart;
        this.timeSlotEnd = timeSlotEnd;
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public User getMentor() {
        return mentor;
    }

    public void setMentor(User mentor) {
        this.mentor = mentor;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public void setSessionId(UUID sessionId) {
        this.sessionId = sessionId;
    }

    public Instant getTimeSlotStart() {
        return timeSlotStart;
    }

    public void setTimeSlotStart(Instant timeSlotStart) {
        this.timeSlotStart = timeSlotStart;
    }

    public Instant getTimeSlotEnd() {
        return timeSlotEnd;
    }

    public void setTimeSlotEnd(Instant timeSlotEnd) {
        this.timeSlotEnd = timeSlotEnd;
    }

    public SlotStatus getStatus() {
        return status;
    }

    public void setStatus(SlotStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
