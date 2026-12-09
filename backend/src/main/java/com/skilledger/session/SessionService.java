package com.skilledger.session;

import com.skilledger.acse.AcseCreditReservationService;
import com.skilledger.acse.AcseSlotReservationService;
import com.skilledger.email.EmailService;
import com.skilledger.exception.*;
import com.skilledger.mentor.CandidateRankingService;
import com.skilledger.model.*;
import com.skilledger.repository.*;
import com.skilledger.video.VideoMeetingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SessionService {

    private static final Logger log = LoggerFactory.getLogger(SessionService.class);

    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final CandidateRankingService rankingService;
    private final AcseSlotReservationService slotService;
    private final AcseCreditReservationService creditService;
    private final NotificationRepository notificationRepository;
    private final AvailabilityRepository availabilityRepository;
    private final SessionReminderLogRepository reminderLogRepository;
    private final EmailService emailService;
    private final VideoMeetingService videoMeetingService;

    public SessionService(SessionRepository sessionRepository,
                          UserRepository userRepository,
                          SkillRepository skillRepository,
                          CandidateRankingService rankingService,
                          AcseSlotReservationService slotService,
                          AcseCreditReservationService creditService,
                          NotificationRepository notificationRepository,
                          AvailabilityRepository availabilityRepository,
                          SessionReminderLogRepository reminderLogRepository,
                          EmailService emailService,
                          VideoMeetingService videoMeetingService) {
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
        this.skillRepository = skillRepository;
        this.rankingService = rankingService;
        this.slotService = slotService;
        this.creditService = creditService;
        this.notificationRepository = notificationRepository;
        this.availabilityRepository = availabilityRepository;
        this.reminderLogRepository = reminderLogRepository;
        this.emailService = emailService;
        this.videoMeetingService = videoMeetingService;
    }

    @Transactional(rollbackFor = Exception.class)
    public Session requestSession(BookingRequest request, String learnerEmail) {
        User learner = userRepository.findByEmail(learnerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found"));
        Skill skill = skillRepository.findById(request.getSkillId())
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found: " + request.getSkillId()));

        User mentor;
        if (request.getPreferredMentorId() != null) {
            mentor = userRepository.findById(request.getPreferredMentorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Mentor not found: " + request.getPreferredMentorId()));
        } else {
            List<CandidateRankingService.RankedCandidate> candidates = rankingService.rankCandidatesForSkill(skill.getId(), learner.getId());
            if (candidates.isEmpty()) {
                throw new ResourceNotFoundException("No mentors available for skill: " + skill.getName());
            }
            mentor = candidates.get(0).getUser();
        }

        if (mentor.getId().equals(learner.getId())) {
            throw new InvalidOperationException("You cannot request a session with yourself.");
        }

        Instant startTime = request.getStartTime();
        Instant endTime = request.getEndTime();
        validateTimeWindow(startTime, endTime);

        // Prevent duplicate/overlapping learner sessions
        List<Session> learnerOverlaps = sessionRepository.findOverlappingLearnerSessions(learner.getId(), startTime, endTime);
        if (!learnerOverlaps.isEmpty()) {
            throw new SlotConflictException(
                    "You already have a pending or confirmed session overlapping with this time.",
                    learner.getId().toString(), startTime.toString(), endTime.toString());
        }

        // Validate against mentor's configured availability (if mentor has active availability)
        validateAgainstMentorAvailability(mentor, startTime, endTime);

        int durationMinutes = (int) ChronoUnit.MINUTES.between(startTime, endTime);
        int creditAmount = Math.max(1, (int) Math.ceil(durationMinutes / 60.0));

        String bookingRef = "SL-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();

        Session session = new Session(bookingRef, learner, mentor, skill,
                startTime, endTime, durationMinutes, creditAmount, Session.SessionStatus.PENDING);
        session.setLearnerNotes(request.getNotes());

        Session saved = sessionRepository.save(session);

        // Notify mentor in-app
        Notification mentorNotif = new Notification(
                mentor,
                "New Session Request",
                String.format("%s requested a %d-min session for %s.",
                        learner.getFullName(), durationMinutes, skill.getName()),
                Notification.NotificationType.BOOKING_REQUESTED,
                "/sessions"
        );
        notificationRepository.save(mentorNotif);

        // Send actual emails to both Mentor and Mentee
        emailService.sendBookingRequestedEmails(saved);

        log.info("Session REQUESTED: session={}, learner={}, mentor={}", saved.getId(), learner.getId(), mentor.getId());
        return saved;
    }

    @Transactional(rollbackFor = Exception.class)
    public Session acceptSessionRequest(UUID sessionId, String mentorEmail, String responseNotes) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));

        User mentor = userRepository.findByEmail(mentorEmail).orElseThrow();
        if (!session.getMentor().getId().equals(mentor.getId())) {
            throw new InvalidOperationException("Only the designated mentor can accept this session request.");
        }

        if (session.getStatus() != Session.SessionStatus.PENDING) {
            throw new InvalidOperationException("Only PENDING requests can be accepted. Current state: " + session.getStatus());
        }

        if (session.getStartTime().isBefore(Instant.now())) {
            session.setStatus(Session.SessionStatus.EXPIRED);
            sessionRepository.save(session);
            throw new InvalidOperationException("Cannot accept: this session's scheduled start time has already passed.");
        }

        session.setMentorResponseNotes(responseNotes);

        // 1. ACSE Slot Reservation (SERIALIZABLE + UNIQUE DB Constraint)
        try {
            slotService.reserveSlot(session.getMentor(), session.getStartTime(), session.getEndTime(), session.getId());
        } catch (SlotConflictException e) {
            session.setStatus(Session.SessionStatus.FAILED);
            sessionRepository.save(session);
            log.warn("ACSE Slot Conflict on Accept: session={}", sessionId);
            throw new SlotConflictException("Cannot accept request: This time slot is no longer available due to another confirmed booking.",
                    mentor.getId().toString(), session.getStartTime().toString(), session.getEndTime().toString());
        }

        // 2. ACSE Credit Pre-Authorization Escrow
        try {
            creditService.reserveCredits(session.getLearner(), session.getId(), session.getCreditAmount());
        } catch (InsufficientCreditsException e) {
            slotService.releaseSlot(session.getId());
            session.setStatus(Session.SessionStatus.FAILED);
            sessionRepository.save(session);
            log.warn("ACSE Credit Escrow Failed on Accept: learner has insufficient credits.");
            throw new InvalidOperationException("Cannot accept request: The learner has insufficient credit balance.");
        }

        // 3. Provision unique video meeting room
        videoMeetingService.provisionMeeting(session);

        // 4. Confirm Session
        session.setStatus(Session.SessionStatus.CONFIRMED);
        Session confirmed = sessionRepository.save(session);

        // Notify learner
        Notification learnerNotif = new Notification(
                session.getLearner(),
                "Session Request Accepted!",
                String.format("%s accepted your request for %s! Your video room and slot are ready.",
                        mentor.getFullName(), session.getSkill().getName()),
                Notification.NotificationType.SESSION_ACCEPTED,
                "/sessions"
        );
        notificationRepository.save(learnerNotif);

        // Send confirmation emails to both Mentor and Mentee with meeting link
        emailService.sendSessionAcceptedEmails(confirmed);

        log.info("Session ACCEPTED & CONFIRMED via ACSE: session={}, room={}", confirmed.getId(), confirmed.getMeetingRoomId());
        return confirmed;
    }

    @Transactional(rollbackFor = Exception.class)
    public Session rejectSessionRequest(UUID sessionId, String mentorEmail, String responseNotes) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));

        User mentor = userRepository.findByEmail(mentorEmail).orElseThrow();
        if (!session.getMentor().getId().equals(mentor.getId())) {
            throw new InvalidOperationException("Only the designated mentor can decline this session request.");
        }

        if (session.getStatus() != Session.SessionStatus.PENDING) {
            throw new InvalidOperationException("Only PENDING requests can be rejected. Current state: " + session.getStatus());
        }

        session.setMentorResponseNotes(responseNotes);
        session.setStatus(Session.SessionStatus.REJECTED);
        Session rejected = sessionRepository.save(session);

        Notification learnerNotif = new Notification(
                session.getLearner(),
                "Session Request Declined",
                String.format("%s was unable to accept your request for %s.",
                        mentor.getFullName(), session.getSkill().getName()),
                Notification.NotificationType.SESSION_REJECTED,
                "/sessions"
        );
        notificationRepository.save(learnerNotif);

        emailService.sendSessionRejectedEmail(rejected);

        log.info("Session REJECTED: session={}", rejected.getId());
        return rejected;
    }

    @Transactional(rollbackFor = Exception.class)
    public Session requestReschedule(UUID sessionId, String userEmail, Instant newStart, Instant newEnd, String reason) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));

        User requester = userRepository.findByEmail(userEmail).orElseThrow();
        boolean isLearner = session.getLearner().getId().equals(requester.getId());
        boolean isMentor = session.getMentor().getId().equals(requester.getId());

        if (!isLearner && !isMentor) {
            throw new InvalidOperationException("You are not a participant in this session.");
        }

        if (session.getStatus() != Session.SessionStatus.PENDING &&
            session.getStatus() != Session.SessionStatus.CONFIRMED) {
            throw new InvalidOperationException("Cannot reschedule a session in state: " + session.getStatus());
        }

        validateTimeWindow(newStart, newEnd);
        validateAgainstMentorAvailability(session.getMentor(), newStart, newEnd);

        session.setPreviousStatus(session.getStatus());
        session.setProposedStartTime(newStart);
        session.setProposedEndTime(newEnd);
        session.setRescheduleRequestedBy(requester.getId());
        session.setRescheduleReason(reason);
        session.setStatus(Session.SessionStatus.RESCHEDULE_REQUESTED);

        Session updated = sessionRepository.save(session);

        User otherParty = isLearner ? session.getMentor() : session.getLearner();
        Notification notif = new Notification(
                otherParty,
                "Reschedule Requested",
                String.format("%s proposed an alternative time for %s.",
                        requester.getFullName(), session.getSkill().getName()),
                Notification.NotificationType.RESCHEDULE_REQUESTED,
                "/sessions"
        );
        notificationRepository.save(notif);

        emailService.sendRescheduleRequestedEmail(updated, requester, otherParty);

        log.info("Session RESCHEDULE_REQUESTED: session={}, by={}", sessionId, requester.getId());
        return updated;
    }

    @Transactional(rollbackFor = Exception.class)
    public Session acceptReschedule(UUID sessionId, String userEmail) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));

        User acceptor = userRepository.findByEmail(userEmail).orElseThrow();
        boolean isLearner = session.getLearner().getId().equals(acceptor.getId());
        boolean isMentor = session.getMentor().getId().equals(acceptor.getId());

        if (!isLearner && !isMentor) {
            throw new InvalidOperationException("You are not a participant in this session.");
        }

        if (session.getStatus() != Session.SessionStatus.RESCHEDULE_REQUESTED) {
            throw new InvalidOperationException("No pending reschedule request on this session.");
        }

        if (acceptor.getId().equals(session.getRescheduleRequestedBy())) {
            throw new InvalidOperationException("You cannot accept your own reschedule proposal.");
        }

        Instant newStart = session.getProposedStartTime();
        Instant newEnd = session.getProposedEndTime();
        validateTimeWindow(newStart, newEnd);

        Session.SessionStatus targetStatus = session.getPreviousStatus() != null
                ? session.getPreviousStatus()
                : Session.SessionStatus.CONFIRMED;

        // If previously PENDING and mentor is accepting, lock slot + credits now (upgrade to CONFIRMED)
        if (targetStatus == Session.SessionStatus.PENDING && isMentor) {
            slotService.reserveSlot(session.getMentor(), newStart, newEnd, session.getId());
            creditService.reserveCredits(session.getLearner(), session.getId(), session.getCreditAmount());
            videoMeetingService.provisionMeeting(session);
            targetStatus = Session.SessionStatus.CONFIRMED;
        } else if (targetStatus == Session.SessionStatus.CONFIRMED) {
            // Release old slot and reserve new slot atomically
            slotService.releaseSlot(session.getId());
            slotService.reserveSlot(session.getMentor(), newStart, newEnd, session.getId());
        }

        session.setStartTime(newStart);
        session.setEndTime(newEnd);
        session.setDurationMinutes((int) ChronoUnit.MINUTES.between(newStart, newEnd));
        session.setProposedStartTime(null);
        session.setProposedEndTime(null);
        session.setRescheduleRequestedBy(null);
        session.setRescheduleReason(null);
        session.setPreviousStatus(null);
        session.setStatus(targetStatus);

        Session saved = sessionRepository.save(session);

        // Reset reminder logs so new schedule gets fresh reminders
        reminderLogRepository.deleteBySessionId(session.getId());

        User otherParty = isLearner ? session.getMentor() : session.getLearner();
        Notification notif = new Notification(
                otherParty,
                "Session Rescheduled",
                String.format("%s confirmed the new time for %s.",
                        acceptor.getFullName(), session.getSkill().getName()),
                Notification.NotificationType.SESSION_RESCHEDULED,
                "/sessions"
        );
        notificationRepository.save(notif);

        emailService.sendSessionRescheduledEmails(saved);

        log.info("Session RESCHEDULE ACCEPTED: session={}, newStart={}", sessionId, newStart);
        return saved;
    }

    @Transactional(rollbackFor = Exception.class)
    public Session declineReschedule(UUID sessionId, String userEmail) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));

        User decliner = userRepository.findByEmail(userEmail).orElseThrow();
        boolean isLearner = session.getLearner().getId().equals(decliner.getId());
        boolean isMentor = session.getMentor().getId().equals(decliner.getId());

        if (!isLearner && !isMentor) {
            throw new InvalidOperationException("You are not a participant in this session.");
        }

        if (session.getStatus() != Session.SessionStatus.RESCHEDULE_REQUESTED) {
            throw new InvalidOperationException("No pending reschedule request on this session.");
        }

        Session.SessionStatus restoredStatus = session.getPreviousStatus() != null
                ? session.getPreviousStatus()
                : Session.SessionStatus.CONFIRMED;

        session.setProposedStartTime(null);
        session.setProposedEndTime(null);
        session.setRescheduleRequestedBy(null);
        session.setRescheduleReason(null);
        session.setPreviousStatus(null);
        session.setStatus(restoredStatus);

        Session saved = sessionRepository.save(session);

        User otherParty = isLearner ? session.getMentor() : session.getLearner();
        Notification notif = new Notification(
                otherParty,
                "Reschedule Proposal Declined",
                String.format("%s declined the proposed time change for %s. Original schedule remains active.",
                        decliner.getFullName(), session.getSkill().getName()),
                Notification.NotificationType.SESSION_RESCHEDULED,
                "/sessions"
        );
        notificationRepository.save(notif);

        return saved;
    }

    @Transactional(rollbackFor = Exception.class)
    public Session cancelSession(UUID sessionId, String requestingUserEmail) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));

        User user = userRepository.findByEmail(requestingUserEmail).orElseThrow();

        boolean isLearner = session.getLearner().getId().equals(user.getId());
        boolean isMentor = session.getMentor().getId().equals(user.getId());

        if (!isLearner && !isMentor) {
            throw new InvalidOperationException("You are not a participant in this session.");
        }

        if (session.getStatus() == Session.SessionStatus.COMPLETED ||
            session.getStatus() == Session.SessionStatus.SETTLED ||
            session.getStatus() == Session.SessionStatus.CANCELLED ||
            session.getStatus() == Session.SessionStatus.EXPIRED ||
            session.getStatus() == Session.SessionStatus.REJECTED) {
            throw new InvalidOperationException("Session cannot be cancelled from state: " + session.getStatus());
        }

        boolean hadLock = (session.getStatus() == Session.SessionStatus.CONFIRMED ||
                session.getStatus() == Session.SessionStatus.IN_PROGRESS ||
                (session.getStatus() == Session.SessionStatus.RESCHEDULE_REQUESTED &&
                 session.getPreviousStatus() == Session.SessionStatus.CONFIRMED));

        session.setStatus(Session.SessionStatus.CANCELLED);
        Session cancelled = sessionRepository.save(session);

        if (hadLock) {
            slotService.releaseSlot(sessionId);
            creditService.releaseCredits(sessionId);
        }

        User otherParty = isLearner ? session.getMentor() : session.getLearner();
        String cancellerRole = isLearner ? "Learner (" + user.getFullName() + ")" : "Mentor (" + user.getFullName() + ")";

        Notification notif = new Notification(
                otherParty,
                "Session Cancelled",
                String.format("%s cancelled the session for %s. Any reserved credits have been refunded.",
                        cancellerRole, session.getSkill().getName()),
                Notification.NotificationType.SESSION_CANCELLED,
                "/sessions"
        );
        notificationRepository.save(notif);

        emailService.sendSessionCancelledEmail(cancelled, user, otherParty);

        log.info("Session CANCELLED by user={}: session={}, hadLock={}", user.getId(), sessionId, hadLock);
        return cancelled;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> joinVideoSession(UUID sessionId, String userEmail) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Map<String, Object> joinDetails = videoMeetingService.authorizeAndGetJoinDetails(session, user);

        // Transition CONFIRMED -> IN_PROGRESS if session has started
        if (session.getStatus() == Session.SessionStatus.CONFIRMED &&
            !Instant.now().isBefore(session.getStartTime())) {
            session.setStatus(Session.SessionStatus.IN_PROGRESS);
            sessionRepository.save(session);
        } else {
            sessionRepository.save(session); // persist meetingRoomId if newly generated
        }

        return joinDetails;
    }

    @Transactional(readOnly = true)
    public List<Session> getMySessions(String email) {
        User user = userRepository.findByEmail(email).orElseThrow();
        return sessionRepository.findAllByUser(user.getId());
    }

    @Transactional(readOnly = true)
    public List<Session> getIncomingRequests(String mentorEmail) {
        User mentor = userRepository.findByEmail(mentorEmail).orElseThrow();
        return sessionRepository.findByMentorIdAndStatusOrderByStartTimeAsc(mentor.getId(), Session.SessionStatus.PENDING);
    }

    @Transactional(rollbackFor = Exception.class)
    public List<LedgerTransaction> completeAndSettle(UUID sessionId, String mentorEmail) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));

        if (!session.getMentor().getEmail().equals(mentorEmail)) {
            throw new InvalidOperationException("Only the mentor can mark a session as completed.");
        }

        if (session.getStatus() != Session.SessionStatus.CONFIRMED &&
            session.getStatus() != Session.SessionStatus.IN_PROGRESS) {
            throw new InvalidOperationException("Session is not in a completable state: " + session.getStatus());
        }

        session.setStatus(Session.SessionStatus.COMPLETED);
        sessionRepository.save(session);

        String transactionId = "SETTLE-" + session.getId().toString();
        List<LedgerTransaction> txns = creditService.settleSession(session, transactionId);

        session.setStatus(Session.SessionStatus.SETTLED);
        Session settled = sessionRepository.save(session);

        Notification learnerNotif = new Notification(
                session.getLearner(),
                "Session Completed",
                String.format("Your %s session with %s is complete. Please leave a review!",
                        session.getSkill().getName(), session.getMentor().getFullName()),
                Notification.NotificationType.SESSION_COMPLETED,
                "/sessions"
        );
        notificationRepository.save(learnerNotif);

        emailService.sendSessionCompletedEmails(settled);

        log.info("Session SETTLED: session={}, txn={}", sessionId, transactionId);
        return txns;
    }

    // --- Validation Helpers ---

    private void validateTimeWindow(Instant startTime, Instant endTime) {
        if (startTime == null || endTime == null) {
            throw new InvalidOperationException("Start time and end time are required.");
        }
        if (startTime.isBefore(Instant.now())) {
            throw new InvalidOperationException("Session start time must be in the future.");
        }
        if (!endTime.isAfter(startTime)) {
            throw new InvalidOperationException("End time must be after start time.");
        }
        long minutes = ChronoUnit.MINUTES.between(startTime, endTime);
        if (minutes < 15 || minutes > 180) {
            throw new InvalidOperationException("Session duration must be between 15 and 180 minutes.");
        }
    }

    private void validateAgainstMentorAvailability(User mentor, Instant startTime, Instant endTime) {
        List<Availability> activeSlots = availabilityRepository.findByUserIdAndActiveTrue(mentor.getId());
        if (activeSlots.isEmpty()) {
            return; // Mentor has not restricted availability windows
        }

        ZoneId mentorZone;
        try {
            mentorZone = ZoneId.of(mentor.getTimezone());
        } catch (Exception e) {
            mentorZone = ZoneId.of("UTC");
        }

        ZonedDateTime zStart = startTime.atZone(mentorZone);
        ZonedDateTime zEnd = endTime.atZone(mentorZone);

        if (!zStart.toLocalDate().equals(zEnd.toLocalDate())) {
            throw new InvalidOperationException("Session cannot span across midnight in the mentor's timezone (" + mentorZone + ").");
        }

        DayOfWeek day = zStart.getDayOfWeek();
        LocalTime reqStart = zStart.toLocalTime();
        LocalTime reqEnd = zEnd.toLocalTime();

        boolean fitsSlot = activeSlots.stream().anyMatch(slot ->
                slot.getDayOfWeek() == day &&
                !reqStart.isBefore(slot.getStartTime()) &&
                !reqEnd.isAfter(slot.getEndTime())
        );

        if (!fitsSlot) {
            throw new InvalidOperationException(
                    "Requested time (" + day + " " + reqStart + "-" + reqEnd + " " + mentorZone +
                    ") is outside " + mentor.getFullName() + "'s available time slots.");
        }
    }
}
