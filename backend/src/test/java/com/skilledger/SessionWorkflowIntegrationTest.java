package com.skilledger;

import com.skilledger.exception.InvalidOperationException;
import com.skilledger.exception.SlotConflictException;
import com.skilledger.model.*;
import com.skilledger.repository.*;
import com.skilledger.session.BookingRequest;
import com.skilledger.session.SessionScheduler;
import com.skilledger.session.SessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:skilledgertestdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;MODE=PostgreSQL",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class SessionWorkflowIntegrationTest {

    @Autowired private SessionService sessionService;
    @Autowired private SessionScheduler sessionScheduler;
    @Autowired private UserRepository userRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private CreditAccountRepository creditAccountRepository;
    @Autowired private EmailLogRepository emailLogRepository;
    @Autowired private SessionReminderLogRepository reminderLogRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private AvailabilityRepository availabilityRepository;

    private User learner;
    private User mentor;
    private User outsider;
    private Skill skill;

    @BeforeEach
    void setup() {
        learner = userRepository.findByEmail("bob@skilledger.io").orElseThrow();
        mentor = userRepository.findByEmail("alice@skilledger.io").orElseThrow();
        outsider = userRepository.findByEmail("carol@skilledger.io").orElseThrow();
        skill = skillRepository.findBySlug("java").orElseThrow();

        // Clear mentor's fixed availability windows for flexible future-instant test scheduling
        availabilityRepository.findByUserIdAndActiveTrue(mentor.getId()).forEach(a -> {
            a.setActive(false);
            availabilityRepository.save(a);
        });
    }

    @Test
    void fullBookingAcceptJoinRescheduleAndCancelFlow() {
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS);
        Instant end = start.plus(60, ChronoUnit.MINUTES);

        BookingRequest req = new BookingRequest();
        req.setSkillId(skill.getId());
        req.setPreferredMentorId(mentor.getId());
        req.setStartTime(start);
        req.setEndTime(end);
        req.setNotes("Spring Boot ACSE architecture deep dive");

        // 1. Learner requests session -> PENDING
        Session pending = sessionService.requestSession(req, learner.getEmail());
        assertEquals(Session.SessionStatus.PENDING, pending.getStatus());
        assertNull(pending.getMeetingRoomId(), "Meeting room must NOT be provisioned before acceptance");

        // Email logs created for both mentor and mentee
        List<EmailLog> reqEmails = emailLogRepository.findBySessionIdOrderByCreatedAtDesc(pending.getId());
        assertEquals(2, reqEmails.size());

        // 2. Duplicate/overlapping learner request is blocked
        assertThrows(SlotConflictException.class, () -> sessionService.requestSession(req, learner.getEmail()));

        // 3. Mentor accepts -> CONFIRMED + unique meeting room + credit escrow
        int initialAvailable = creditAccountRepository.findByUserId(learner.getId()).orElseThrow().getAvailableCredits();
        Session confirmed = sessionService.acceptSessionRequest(pending.getId(), mentor.getEmail(), "Looking forward!");
        assertEquals(Session.SessionStatus.CONFIRMED, confirmed.getStatus());
        assertNotNull(confirmed.getMeetingRoomId());
        assertTrue(confirmed.getMeetingRoomId().startsWith("skilledger-"));

        CreditAccount afterAccept = creditAccountRepository.findByUserId(learner.getId()).orElseThrow();
        assertEquals(initialAvailable - 1, afterAccept.getAvailableCredits());
        assertEquals(1, afterAccept.getReservedCredits());

        // 4. Another learner cannot book the exact same confirmed slot
        BookingRequest competingReq = new BookingRequest();
        competingReq.setSkillId(skill.getId());
        competingReq.setPreferredMentorId(mentor.getId());
        competingReq.setStartTime(start);
        competingReq.setEndTime(end);
        competingReq.setNotes("Competing booking");
        Session competingPending = sessionService.requestSession(competingReq, outsider.getEmail());
        assertThrows(SlotConflictException.class,
                () -> sessionService.acceptSessionRequest(competingPending.getId(), mentor.getEmail(), "Try accept"));

        // 5. Unauthorized outsider cannot join video session
        assertThrows(InvalidOperationException.class,
                () -> sessionService.joinVideoSession(confirmed.getId(), outsider.getEmail()));

        // 6. Joining too early (> 10m before start) is blocked by backend
        assertThrows(InvalidOperationException.class,
                () -> sessionService.joinVideoSession(confirmed.getId(), learner.getEmail()));

        // 7. Reschedule request & acceptance
        Instant newStart = start.plus(1, ChronoUnit.DAYS);
        Instant newEnd = newStart.plus(60, ChronoUnit.MINUTES);
        Session reschedReq = sessionService.requestReschedule(confirmed.getId(), mentor.getEmail(), newStart, newEnd, "Conflict came up");
        assertEquals(Session.SessionStatus.RESCHEDULE_REQUESTED, reschedReq.getStatus());

        // Requester cannot accept own reschedule
        assertThrows(InvalidOperationException.class,
                () -> sessionService.acceptReschedule(reschedReq.getId(), mentor.getEmail()));

        Session rescheduled = sessionService.acceptReschedule(reschedReq.getId(), learner.getEmail());
        assertEquals(Session.SessionStatus.CONFIRMED, rescheduled.getStatus());
        assertEquals(newStart, rescheduled.getStartTime());

        // 8. Cancel confirmed session -> refunds reserved credit
        Session cancelled = sessionService.cancelSession(rescheduled.getId(), learner.getEmail());
        assertEquals(Session.SessionStatus.CANCELLED, cancelled.getStatus());

        CreditAccount afterCancel = creditAccountRepository.findByUserId(learner.getId()).orElseThrow();
        assertEquals(initialAvailable, afterCancel.getAvailableCredits());
        assertEquals(0, afterCancel.getReservedCredits());
    }

    @Test
    void joinWindowAllowsAuthorizedParticipantsWithinTenMinutes() {
        Instant start = Instant.now().plus(5, ChronoUnit.MINUTES);
        Instant end = start.plus(45, ChronoUnit.MINUTES);

        BookingRequest req = new BookingRequest();
        req.setSkillId(skill.getId());
        req.setPreferredMentorId(mentor.getId());
        req.setStartTime(start);
        req.setEndTime(end);
        req.setNotes("Immediate join test");

        Session pending = sessionService.requestSession(req, learner.getEmail());
        Session confirmed = sessionService.acceptSessionRequest(pending.getId(), mentor.getEmail(), "Ready");

        Map<String, Object> learnerJoin = sessionService.joinVideoSession(confirmed.getId(), learner.getEmail());
        Map<String, Object> mentorJoin = sessionService.joinVideoSession(confirmed.getId(), mentor.getEmail());

        assertEquals(learnerJoin.get("roomName"), mentorJoin.get("roomName"));
        assertEquals("MENTEE", learnerJoin.get("role"));
        assertEquals("MENTOR", mentorJoin.get("role"));
    }

    @Test
    void reminderSchedulerDispatchesOnceWithoutDuplicates() {
        Instant start = Instant.now().plus(50, ChronoUnit.MINUTES); // Within 1-hour reminder window
        Instant end = start.plus(60, ChronoUnit.MINUTES);

        BookingRequest req = new BookingRequest();
        req.setSkillId(skill.getId());
        req.setPreferredMentorId(mentor.getId());
        req.setStartTime(start);
        req.setEndTime(end);
        req.setNotes("Reminder scheduler test");

        Session pending = sessionService.requestSession(req, learner.getEmail());
        Session confirmed = sessionService.acceptSessionRequest(pending.getId(), mentor.getEmail(), "See you soon");

        sessionScheduler.processSessionsAndReminders();
        assertTrue(reminderLogRepository.existsBySessionIdAndReminderType(
                confirmed.getId(), SessionReminderLog.ReminderType.REMINDER_1H));

        long emailCountAfterFirstRun = emailLogRepository.findBySessionIdOrderByCreatedAtDesc(confirmed.getId()).size();
        // Second run must NOT send duplicate reminders
        sessionScheduler.processSessionsAndReminders();
        long emailCountAfterSecondRun = emailLogRepository.findBySessionIdOrderByCreatedAtDesc(confirmed.getId()).size();
        assertEquals(emailCountAfterFirstRun, emailCountAfterSecondRun);
    }
}
