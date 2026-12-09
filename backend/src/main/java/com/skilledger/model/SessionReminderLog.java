package com.skilledger.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "session_reminder_logs", uniqueConstraints = {
    @UniqueConstraint(name = "uk_session_reminder_type", columnNames = {"session_id", "reminder_type"})
})
public class SessionReminderLog {

    public enum ReminderType {
        REMINDER_24H,
        REMINDER_1H,
        REMINDER_10M
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "reminder_type", nullable = false, length = 30)
    private ReminderType reminderType;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt = Instant.now();

    public SessionReminderLog() {}

    public SessionReminderLog(UUID sessionId, ReminderType reminderType) {
        this.sessionId = sessionId;
        this.reminderType = reminderType;
        this.sentAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getSessionId() { return sessionId; }
    public void setSessionId(UUID sessionId) { this.sessionId = sessionId; }
    public ReminderType getReminderType() { return reminderType; }
    public void setReminderType(ReminderType reminderType) { this.reminderType = reminderType; }
    public Instant getSentAt() { return sentAt; }
    public void setSentAt(Instant sentAt) { this.sentAt = sentAt; }
}
