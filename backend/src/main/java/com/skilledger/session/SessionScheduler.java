package com.skilledger.session;

import com.skilledger.email.EmailService;
import com.skilledger.model.Notification;
import com.skilledger.model.Session;
import com.skilledger.model.SessionReminderLog;
import com.skilledger.repository.NotificationRepository;
import com.skilledger.repository.SessionReminderLogRepository;
import com.skilledger.repository.SessionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Server-side scheduler that:
 * 1. Expires past-due PENDING / RESCHEDULE_REQUESTED sessions.
 * 2. Transitions CONFIRMED sessions to IN_PROGRESS when startTime is reached.
 * 3. Dispatches 24-hour, 1-hour, and 10-minute email + in-app reminders.
 * 4. Retries failed email deliveries.
 */
@Component
public class SessionScheduler {

    private static final Logger log = LoggerFactory.getLogger(SessionScheduler.class);

    private final SessionRepository sessionRepository;
    private final SessionReminderLogRepository reminderLogRepository;
    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    public SessionScheduler(SessionRepository sessionRepository,
                            SessionReminderLogRepository reminderLogRepository,
                            NotificationRepository notificationRepository,
                            EmailService emailService) {
        this.sessionRepository = sessionRepository;
        this.reminderLogRepository = reminderLogRepository;
        this.notificationRepository = notificationRepository;
        this.emailService = emailService;
    }

    @Scheduled(fixedDelay = 60000) // Every 60 seconds
    @Transactional
    public void processSessionsAndReminders() {
        Instant now = Instant.now();

        // 1. Expire past-due pending requests
        List<Session> expired = sessionRepository.findExpiredRequests(now);
        for (Session s : expired) {
            s.setStatus(Session.SessionStatus.EXPIRED);
            sessionRepository.save(s);
            notificationRepository.save(new Notification(
                    s.getLearner(),
                    "Session Request Expired",
                    "Your request for " + s.getSkill().getName() + " with " + s.getMentor().getFullName() + " expired because the scheduled time passed.",
                    Notification.NotificationType.SESSION_EXPIRED,
                    "/sessions"
            ));
            log.info("Expired stale session request: {}", s.getId());
        }

        // 2. Process active confirmed / in-progress sessions
        List<Session> activeSessions = sessionRepository.findByStatusIn(
                List.of(Session.SessionStatus.CONFIRMED, Session.SessionStatus.IN_PROGRESS));

        for (Session s : activeSessions) {
            // Transition CONFIRMED -> IN_PROGRESS when scheduled start arrives
            if (s.getStatus() == Session.SessionStatus.CONFIRMED &&
                !now.isBefore(s.getStartTime()) && now.isBefore(s.getEndTime())) {
                s.setStatus(Session.SessionStatus.IN_PROGRESS);
                sessionRepository.save(s);
            }

            if (!s.getStartTime().isAfter(now)) {
                continue; // Already started; no pre-session reminders needed
            }

            long minutesUntilStart = ChronoUnit.MINUTES.between(now, s.getStartTime());

            // 24-hour reminder window: between 61 mins and 24 hours (1440 mins)
            if (minutesUntilStart <= 1440 && minutesUntilStart > 60) {
                dispatchReminderIfNotSent(s, SessionReminderLog.ReminderType.REMINDER_24H, "24 hours");
            }
            // 1-hour reminder window: between 11 mins and 60 mins
            else if (minutesUntilStart <= 60 && minutesUntilStart > 10) {
                dispatchReminderIfNotSent(s, SessionReminderLog.ReminderType.REMINDER_1H, "1 hour");
            }
            // 10-minute reminder window: 0 to 10 mins
            else if (minutesUntilStart <= 10) {
                dispatchReminderIfNotSent(s, SessionReminderLog.ReminderType.REMINDER_10M, "10 minutes");
            }
        }

        // 3. Retry failed email deliveries
        emailService.retryFailedEmails();
    }

    private void dispatchReminderIfNotSent(Session session, SessionReminderLog.ReminderType type, String label) {
        if (reminderLogRepository.existsBySessionIdAndReminderType(session.getId(), type)) {
            return;
        }

        reminderLogRepository.save(new SessionReminderLog(session.getId(), type));

        String notifMsg = String.format("Your %s session (%s & %s) starts in %s.",
                session.getSkill().getName(),
                session.getMentor().getFullName(),
                session.getLearner().getFullName(),
                label);

        notificationRepository.save(new Notification(
                session.getLearner(), "Session Reminder (" + label + ")", notifMsg,
                Notification.NotificationType.SESSION_REMINDER, "/sessions"));

        notificationRepository.save(new Notification(
                session.getMentor(), "Session Reminder (" + label + ")", notifMsg,
                Notification.NotificationType.SESSION_REMINDER, "/sessions"));

        emailService.sendReminderEmails(session, type.name(), label);
        log.info("Dispatched {} reminder for session={}", type, session.getId());
    }
}
