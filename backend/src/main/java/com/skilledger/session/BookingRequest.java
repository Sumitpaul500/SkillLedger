package com.skilledger.session;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public class BookingRequest {

    @NotNull(message = "skillId is required")
    private UUID skillId;

    private UUID preferredMentorId;

    @NotNull(message = "startTime is required")
    @Future(message = "Session must be in the future")
    private Instant startTime;

    @NotNull(message = "endTime is required")
    private Instant endTime;

    private String notes;

    public UUID getSkillId() { return skillId; }
    public void setSkillId(UUID skillId) { this.skillId = skillId; }
    public UUID getPreferredMentorId() { return preferredMentorId; }
    public void setPreferredMentorId(UUID preferredMentorId) { this.preferredMentorId = preferredMentorId; }
    public Instant getStartTime() { return startTime; }
    public void setStartTime(Instant startTime) { this.startTime = startTime; }
    public Instant getEndTime() { return endTime; }
    public void setEndTime(Instant endTime) { this.endTime = endTime; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
