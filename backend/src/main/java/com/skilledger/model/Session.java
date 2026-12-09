package com.skilledger.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sessions", indexes = {
    @Index(name = "idx_session_learner", columnList = "learner_id"),
    @Index(name = "idx_session_mentor", columnList = "mentor_id"),
    @Index(name = "idx_session_status", columnList = "status")
})
public class Session {

    public enum SessionStatus {
        PENDING,              // Learner sent request, waiting for mentor response
        ACCEPTED,             // Mentor accepted, pending ACSE slot & credit lock
        REJECTED,             // Mentor declined request
        RESCHEDULE_REQUESTED, // Participant proposed an alternative time
        CONFIRMED,            // ACSE slot & credit lock completed
        IN_PROGRESS,          // Session active
        COMPLETED,            // Concluded by mentor
        SETTLED,              // Idempotent credit transfer completed
        CANCELLED,            // Cancelled by learner or mentor (credits refunded)
        EXPIRED,              // Pending request expired because scheduled start time passed
        FAILED                // ACSE collision or system error
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "booking_reference", nullable = false, unique = true, length = 60)
    private String bookingReference;

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"passwordHash", "roles", "hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "learner_id", nullable = false)
    private User learner;

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"passwordHash", "roles", "hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mentor_id", nullable = false)
    private User mentor;

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Column(name = "rerouted_from_mentor_id")
    private UUID reroutedFromMentorId;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @Column(name = "credit_amount", nullable = false)
    private Integer creditAmount = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SessionStatus status = SessionStatus.PENDING;

    @Column(name = "learner_notes", columnDefinition = "TEXT")
    private String learnerNotes;

    @Column(name = "mentor_response_notes", columnDefinition = "TEXT")
    private String mentorResponseNotes;

    @Column(name = "meeting_link", length = 500)
    private String meetingLink;

    @Column(name = "meeting_room_id", length = 150)
    private String meetingRoomId;

    @Column(name = "proposed_start_time")
    private Instant proposedStartTime;

    @Column(name = "proposed_end_time")
    private Instant proposedEndTime;

    @Column(name = "reschedule_requested_by")
    private UUID rescheduleRequestedBy;

    @Column(name = "reschedule_reason", columnDefinition = "TEXT")
    private String rescheduleReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 30)
    private SessionStatus previousStatus;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt = Instant.now();

    public Session() {}

    public Session(String bookingReference, User learner, User mentor, Skill skill, 
                   Instant startTime, Instant endTime, Integer durationMinutes, 
                   Integer creditAmount, SessionStatus status) {
        this.bookingReference = bookingReference;
        this.learner = learner;
        this.mentor = mentor;
        this.skill = skill;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMinutes = durationMinutes;
        this.creditAmount = creditAmount;
        this.status = status;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getBookingReference() {
        return bookingReference;
    }

    public void setBookingReference(String bookingReference) {
        this.bookingReference = bookingReference;
    }

    public User getLearner() {
        return learner;
    }

    public void setLearner(User learner) {
        this.learner = learner;
    }

    public User getMentor() {
        return mentor;
    }

    public void setMentor(User mentor) {
        this.mentor = mentor;
    }

    public Skill getSkill() {
        return skill;
    }

    public void setSkill(Skill skill) {
        this.skill = skill;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public void setStartTime(Instant startTime) {
        this.startTime = startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public void setEndTime(Instant endTime) {
        this.endTime = endTime;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Integer getCreditAmount() {
        return creditAmount;
    }

    public void setCreditAmount(Integer creditAmount) {
        this.creditAmount = creditAmount;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public void setStatus(SessionStatus status) {
        this.status = status;
    }

    public String getMeetingLink() {
        return meetingLink;
    }

    public void setMeetingLink(String meetingLink) {
        this.meetingLink = meetingLink;
    }

    public String getMeetingRoomId() {
        return meetingRoomId;
    }

    public void setMeetingRoomId(String meetingRoomId) {
        this.meetingRoomId = meetingRoomId;
    }

    public Instant getProposedStartTime() {
        return proposedStartTime;
    }

    public void setProposedStartTime(Instant proposedStartTime) {
        this.proposedStartTime = proposedStartTime;
    }

    public Instant getProposedEndTime() {
        return proposedEndTime;
    }

    public void setProposedEndTime(Instant proposedEndTime) {
        this.proposedEndTime = proposedEndTime;
    }

    public UUID getRescheduleRequestedBy() {
        return rescheduleRequestedBy;
    }

    public void setRescheduleRequestedBy(UUID rescheduleRequestedBy) {
        this.rescheduleRequestedBy = rescheduleRequestedBy;
    }

    public String getRescheduleReason() {
        return rescheduleReason;
    }

    public void setRescheduleReason(String rescheduleReason) {
        this.rescheduleReason = rescheduleReason;
    }

    public SessionStatus getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(SessionStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    public String getLearnerNotes() {
        return learnerNotes;
    }

    public void setLearnerNotes(String learnerNotes) {
        this.learnerNotes = learnerNotes;
    }

    public String getMentorResponseNotes() {
        return mentorResponseNotes;
    }

    public void setMentorResponseNotes(String mentorResponseNotes) {
        this.mentorResponseNotes = mentorResponseNotes;
    }

    public UUID getReroutedFromMentorId() {
        return reroutedFromMentorId;
    }

    public void setReroutedFromMentorId(UUID reroutedFromMentorId) {
        this.reroutedFromMentorId = reroutedFromMentorId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
