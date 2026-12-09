package com.skilledger.video;

import com.skilledger.exception.InvalidOperationException;
import com.skilledger.model.Session;
import com.skilledger.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Map;

/**
 * Provisions unique, unguessable Jitsi Meet rooms upon session acceptance
 * and enforces backend participant + time-window authorization before joining.
 */
@Service
public class VideoMeetingService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int JOIN_EARLY_MINUTES = 10;
    private static final int JOIN_LATE_GRACE_MINUTES = 15;

    @Value("${app.video.jitsi-domain:meet.jit.si}")
    private String jitsiDomain;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    /**
     * Generates a cryptographically random, session-unique Jitsi room ID
     * and sets both meetingRoomId and meetingLink on the session.
     */
    public void provisionMeeting(Session session) {
        if (session.getMeetingRoomId() != null && !session.getMeetingRoomId().isBlank()) {
            return; // Already provisioned
        }
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String shortRef = session.getBookingReference().replaceAll("[^A-Za-z0-9]", "").toLowerCase();
        String roomId = "skilledger-" + shortRef + "-" + token;

        session.setMeetingRoomId(roomId);
        // App dashboard/session call route for emails
        session.setMeetingLink(frontendUrl + "/sessions?join=" + session.getId());
    }

    /**
     * Authorizes a participant to join the video room, enforcing:
     * 1. User must be either the mentor or learner of this session.
     * 2. Session status must be CONFIRMED, ACCEPTED, or IN_PROGRESS.
     * 3. Current time must be within [startTime - 10 min, endTime + 15 min].
     */
    public Map<String, Object> authorizeAndGetJoinDetails(Session session, User user) {
        boolean isMentor = session.getMentor().getId().equals(user.getId());
        boolean isLearner = session.getLearner().getId().equals(user.getId());

        if (!isMentor && !isLearner) {
            throw new InvalidOperationException("Access denied: You are not a participant of this session.");
        }

        if (session.getStatus() != Session.SessionStatus.CONFIRMED &&
            session.getStatus() != Session.SessionStatus.ACCEPTED &&
            session.getStatus() != Session.SessionStatus.IN_PROGRESS) {
            throw new InvalidOperationException("Video meeting is only available for confirmed or in-progress sessions. Current status: " + session.getStatus());
        }

        if (session.getMeetingRoomId() == null || session.getMeetingRoomId().isBlank()) {
            provisionMeeting(session);
        }

        Instant now = Instant.now();
        Instant windowStart = session.getStartTime().minus(JOIN_EARLY_MINUTES, ChronoUnit.MINUTES);
        Instant windowEnd = session.getEndTime().plus(JOIN_LATE_GRACE_MINUTES, ChronoUnit.MINUTES);

        if (now.isBefore(windowStart)) {
            long minutesUntil = ChronoUnit.MINUTES.between(now, windowStart) + 1;
            throw new InvalidOperationException(
                    "Meeting room opens 10 minutes before the scheduled start time. Please wait " + minutesUntil + " minute(s).");
        }

        if (now.isAfter(windowEnd)) {
            throw new InvalidOperationException("This session window has already ended.");
        }

        String roomId = session.getMeetingRoomId();
        String externalUrl = "https://" + jitsiDomain + "/" + roomId;

        return Map.of(
                "sessionId", session.getId(),
                "roomName", roomId,
                "domain", jitsiDomain,
                "externalUrl", externalUrl,
                "displayName", user.getFullName(),
                "email", user.getEmail(),
                "role", isMentor ? "MENTOR" : "MENTEE",
                "skillName", session.getSkill().getName(),
                "startTime", session.getStartTime(),
                "endTime", session.getEndTime()
        );
    }
}
