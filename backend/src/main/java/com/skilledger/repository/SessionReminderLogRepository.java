package com.skilledger.repository;

import com.skilledger.model.SessionReminderLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface SessionReminderLogRepository extends JpaRepository<SessionReminderLog, UUID> {
    boolean existsBySessionIdAndReminderType(UUID sessionId, SessionReminderLog.ReminderType reminderType);
    void deleteBySessionId(UUID sessionId);
}
