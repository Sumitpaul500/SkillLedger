package com.skilledger.email;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skilledger.model.EmailLog;
import com.skilledger.model.Session;
import com.skilledger.model.User;
import com.skilledger.repository.EmailLogRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final int MAX_RETRIES = 3;
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy 'at' h:mm a z");

    private final EmailLogRepository emailLogRepository;
    private final JavaMailSender mailSender;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${app.mail.resend-api-key:}")
    private String resendApiKey;

    @Value("${app.mail.from:SkillLedger <noreply@skilledger.io>}")
    private String fromAddress;

    @Value("${spring.mail.host:}")
    private String smtpHost;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public EmailService(EmailLogRepository emailLogRepository,
                        ObjectProvider<JavaMailSender> mailSenderProvider,
                        ObjectMapper objectMapper) {
        this.emailLogRepository = emailLogRepository;
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    public boolean isConfigured() {
        return (resendApiKey != null && !resendApiKey.isBlank()) ||
               (smtpHost != null && !smtpHost.isBlank() && mailSender != null);
    }

    // --- Lifecycle Email Dispatchers ---

    public void sendBookingRequestedEmails(Session session) {
        // 1. To Mentor: New booking request
        sendSessionEmail(
                "BOOKING_REQUEST_MENTOR:" + session.getId(),
                session,
                session.getMentor(),
                "NEW_BOOKING_REQUEST",
                "New Mentorship Request: " + session.getSkill().getName() + " from " + session.getLearner().getFullName(),
                "New Session Request",
                "You have received a new mentorship session request from <strong>" + esc(session.getLearner().getFullName()) + "</strong>. Review the details below and accept or propose an alternative time in your dashboard.",
                frontendUrl + "/sessions",
                "Review Request"
        );

        // 2. To Mentee: Booking request submitted (Pending)
        sendSessionEmail(
                "BOOKING_SUBMITTED_MENTEE:" + session.getId(),
                session,
                session.getLearner(),
                "BOOKING_SUBMITTED",
                "Booking Request Submitted (Pending): " + session.getSkill().getName(),
                "Request Submitted",
                "Your mentorship session request with <strong>" + esc(session.getMentor().getFullName()) + "</strong> has been submitted and is currently <strong>PENDING</strong> mentor approval.",
                frontendUrl + "/sessions",
                "Track Status"
        );
    }

    public void sendSessionAcceptedEmails(Session session) {
        String joinUrl = session.getMeetingLink() != null ? session.getMeetingLink() : (frontendUrl + "/sessions");
        String msgMentee = "Great news! <strong>" + esc(session.getMentor().getFullName()) + "</strong> accepted your mentorship request. Your time slot is confirmed and a secure video room has been provisioned.";
        String msgMentor = "You accepted the mentorship session with <strong>" + esc(session.getLearner().getFullName()) + "</strong>. Your calendar slot is locked and the video room is ready.";

        sendSessionEmail("ACCEPTED_MENTEE:" + session.getId(), session, session.getLearner(),
                "SESSION_ACCEPTED", "Session Confirmed: " + session.getSkill().getName() + " with " + session.getMentor().getFullName(),
                "Session Accepted & Confirmed", msgMentee, joinUrl, "View / Join Session");

        sendSessionEmail("ACCEPTED_MENTOR:" + session.getId(), session, session.getMentor(),
                "SESSION_ACCEPTED", "Session Confirmed: " + session.getSkill().getName() + " with " + session.getLearner().getFullName(),
                "Session Accepted & Confirmed", msgMentor, joinUrl, "View / Join Session");
    }

    public void sendSessionRejectedEmail(Session session) {
        String reason = session.getMentorResponseNotes() != null && !session.getMentorResponseNotes().isBlank()
                ? "<br/><br/><strong>Mentor Note:</strong> \"" + esc(session.getMentorResponseNotes()) + "\""
                : "";
        sendSessionEmail(
                "REJECTED_MENTEE:" + session.getId(),
                session,
                session.getLearner(),
                "SESSION_REJECTED",
                "Session Request Declined: " + session.getSkill().getName(),
                "Request Declined",
                "<strong>" + esc(session.getMentor().getFullName()) + "</strong> was unable to accept your session request at the requested time." + reason,
                frontendUrl + "/explore",
                "Browse Other Mentors"
        );
    }

    public void sendRescheduleRequestedEmail(Session session, User requester, User recipient) {
        String proposedFormatted = formatInstant(session.getProposedStartTime(), recipient.getTimezone());
        String reason = session.getRescheduleReason() != null && !session.getRescheduleReason().isBlank()
                ? "<br/><strong>Reason:</strong> \"" + esc(session.getRescheduleReason()) + "\""
                : "";
        sendSessionEmail(
                "RESCHEDULE_REQ:" + session.getId() + ":" + (session.getUpdatedAt() != null ? session.getUpdatedAt().toEpochMilli() : System.currentTimeMillis()),
                session,
                recipient,
                "RESCHEDULE_REQUESTED",
                "Reschedule Requested: " + session.getSkill().getName(),
                "Alternative Time Proposed",
                "<strong>" + esc(requester.getFullName()) + "</strong> proposed a new time for your session: <strong>" + esc(proposedFormatted) + "</strong>." + reason,
                frontendUrl + "/sessions",
                "Respond to Reschedule"
        );
    }

    public void sendSessionRescheduledEmails(Session session) {
        String suffix = String.valueOf(session.getStartTime().toEpochMilli());
        String joinUrl = session.getMeetingLink() != null ? session.getMeetingLink() : (frontendUrl + "/sessions");

        sendSessionEmail("RESCHEDULED_MENTEE:" + session.getId() + ":" + suffix, session, session.getLearner(),
                "SESSION_RESCHEDULED", "Session Rescheduled: " + session.getSkill().getName(),
                "Session Rescheduled",
                "Your mentorship session with <strong>" + esc(session.getMentor().getFullName()) + "</strong> has been confirmed for the new scheduled time.",
                joinUrl, "View Updated Session");

        sendSessionEmail("RESCHEDULED_MENTOR:" + session.getId() + ":" + suffix, session, session.getMentor(),
                "SESSION_RESCHEDULED", "Session Rescheduled: " + session.getSkill().getName(),
                "Session Rescheduled",
                "Your mentorship session with <strong>" + esc(session.getLearner().getFullName()) + "</strong> has been confirmed for the new scheduled time.",
                joinUrl, "View Updated Session");
    }

    public void sendSessionCancelledEmail(Session session, User canceller, User recipient) {
        sendSessionEmail(
                "CANCELLED:" + session.getId() + ":" + recipient.getId(),
                session,
                recipient,
                "SESSION_CANCELLED",
                "Session Cancelled: " + session.getSkill().getName(),
                "Session Cancelled",
                "<strong>" + esc(canceller.getFullName()) + "</strong> cancelled this session. Any escrowed credits have been refunded to the learner.",
                frontendUrl + "/sessions",
                "Open Dashboard"
        );
    }

    public void sendReminderEmails(Session session, String reminderKey, String timeframeLabel) {
        String joinUrl = session.getMeetingLink() != null ? session.getMeetingLink() : (frontendUrl + "/sessions");
        String body = "Reminder: Your mentorship session for <strong>" + esc(session.getSkill().getName()) + "</strong> starts in <strong>" + esc(timeframeLabel) + "</strong>. The Join Session button will be active 10 minutes before start time.";

        sendSessionEmail(reminderKey + ":" + session.getId() + ":MENTEE", session, session.getLearner(),
                reminderKey, "Reminder (" + timeframeLabel + "): " + session.getSkill().getName(),
                "Upcoming Session Reminder", body, joinUrl, "Go to Session");

        sendSessionEmail(reminderKey + ":" + session.getId() + ":MENTOR", session, session.getMentor(),
                reminderKey, "Reminder (" + timeframeLabel + "): " + session.getSkill().getName(),
                "Upcoming Session Reminder", body, joinUrl, "Go to Session");
    }

    public void sendSessionCompletedEmails(Session session) {
        sendSessionEmail("COMPLETED_MENTEE:" + session.getId(), session, session.getLearner(),
                "SESSION_COMPLETED", "Session Completed: " + session.getSkill().getName(),
                "Session Completed",
                "Your session with <strong>" + esc(session.getMentor().getFullName()) + "</strong> has been marked completed and credits have been settled. Please leave a review!",
                frontendUrl + "/sessions", "Leave a Review");

        sendSessionEmail("COMPLETED_MENTOR:" + session.getId(), session, session.getMentor(),
                "SESSION_COMPLETED", "Session Completed & Settled: " + session.getSkill().getName(),
                "Session Completed",
                "Your session with <strong>" + esc(session.getLearner().getFullName()) + "</strong> is complete and <strong>" + session.getCreditAmount() + " credit(s)</strong> have been credited to your account.",
                frontendUrl + "/ledger", "View Credit Ledger");
    }

    // --- Core Send & Retry Logic ---

    @Transactional
    public void sendSessionEmail(String idempotencyKey, Session session, User recipient,
                                 String eventType, String subject, String heading,
                                 String introHtml, String ctaUrl, String ctaLabel) {
        if (emailLogRepository.existsByIdempotencyKey(idempotencyKey)) {
            log.debug("Skipping duplicate email with idempotencyKey={}", idempotencyKey);
            return;
        }

        String html = buildHtmlTemplate(session, recipient, heading, introHtml, ctaUrl, ctaLabel);
        EmailLog logEntry = new EmailLog(idempotencyKey, session.getId(), recipient.getEmail(), eventType, subject, html);
        logEntry = emailLogRepository.save(logEntry);

        deliverAndRecord(logEntry);
    }

    @Transactional
    public void retryFailedEmails() {
        List<EmailLog> failedLogs = emailLogRepository.findByStatusAndRetryCountLessThan(
                EmailLog.DeliveryStatus.FAILED, MAX_RETRIES);
        for (EmailLog entry : failedLogs) {
            if (!isConfigured()) {
                // Do not burn retries if no provider is configured
                return;
            }
            entry.setRetryCount(entry.getRetryCount() + 1);
            deliverAndRecord(entry);
        }
    }

    private void deliverAndRecord(EmailLog entry) {
        try {
            if (resendApiKey != null && !resendApiKey.isBlank()) {
                sendViaResend(entry.getRecipientEmail(), entry.getSubject(), entry.getHtmlBody());
            } else if (smtpHost != null && !smtpHost.isBlank() && mailSender != null) {
                sendViaSmtp(entry.getRecipientEmail(), entry.getSubject(), entry.getHtmlBody());
            } else {
                entry.setStatus(EmailLog.DeliveryStatus.FAILED);
                entry.setLastError("No email provider configured (set RESEND_API_KEY or SMTP_HOST).");
                emailLogRepository.save(entry);
                log.warn("Email NOT sent (no provider configured) for event={}, recipient={}", entry.getEventType(), entry.getRecipientEmail());
                return;
            }
            entry.setStatus(EmailLog.DeliveryStatus.SENT);
            entry.setSentAt(Instant.now());
            entry.setLastError(null);
            emailLogRepository.save(entry);
            log.info("Email SENT successfully: event={}, recipient={}", entry.getEventType(), entry.getRecipientEmail());
        } catch (Exception ex) {
            entry.setStatus(EmailLog.DeliveryStatus.FAILED);
            entry.setLastError(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
            emailLogRepository.save(entry);
            log.error("Email delivery FAILED: event={}, recipient={}, error={}", entry.getEventType(), entry.getRecipientEmail(), entry.getLastError());
        }
    }

    private void sendViaSmtp(String to, String subject, String htmlBody) throws Exception {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(fromAddress);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        mailSender.send(message);
    }

    private void sendViaResend(String to, String subject, String htmlBody) throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of(
                "from", fromAddress,
                "to", List.of(to),
                "subject", subject,
                "html", htmlBody
        ));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.resend.com/emails"))
                .header("Authorization", "Bearer " + resendApiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Resend API error (" + response.statusCode() + "): " + response.body());
        }
    }

    private String buildHtmlTemplate(Session session, User recipient, String heading,
                                     String introHtml, String ctaUrl, String ctaLabel) {
        String scheduledTime = formatInstant(session.getStartTime(), recipient.getTimezone());
        String topic = session.getLearnerNotes() != null && !session.getLearnerNotes().isBlank()
                ? esc(session.getLearnerNotes())
                : esc(session.getSkill().getName());

        return """
            <!DOCTYPE html>
            <html>
            <head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0"></head>
            <body style="margin:0;padding:0;background-color:#f8fafc;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#0f172a;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:24px 12px;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0" style="max-width:600px;width:100%%;background:#ffffff;border-radius:16px;border:1px solid #e2e8f0;overflow:hidden;">
                    <tr>
                      <td style="background:#4f46e5;padding:24px 32px;color:#ffffff;">
                        <div style="font-size:12px;letter-spacing:1px;text-transform:uppercase;opacity:0.85;font-weight:700;">SkillLedger Mentorship</div>
                        <h1 style="margin:6px 0 0 0;font-size:22px;font-weight:800;">%s</h1>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:28px 32px;">
                        <p style="margin:0 0 16px 0;font-size:15px;line-height:1.6;">Hi %s,</p>
                        <p style="margin:0 0 24px 0;font-size:15px;line-height:1.6;color:#334155;">%s</p>
                        <table width="100%%" cellpadding="10" cellspacing="0" style="background:#f8fafc;border:1px solid #e2e8f0;border-radius:12px;font-size:13px;margin-bottom:24px;">
                          <tr><td style="color:#64748b;width:140px;font-weight:600;">Reference</td><td style="font-family:monospace;font-weight:700;">%s</td></tr>
                          <tr><td style="color:#64748b;font-weight:600;">Mentor</td><td>%s</td></tr>
                          <tr><td style="color:#64748b;font-weight:600;">Mentee</td><td>%s</td></tr>
                          <tr><td style="color:#64748b;font-weight:600;">Skill</td><td>%s</td></tr>
                          <tr><td style="color:#64748b;font-weight:600;">Topic / Purpose</td><td>%s</td></tr>
                          <tr><td style="color:#64748b;font-weight:600;">Scheduled Time</td><td><strong>%s</strong></td></tr>
                          <tr><td style="color:#64748b;font-weight:600;">Duration</td><td>%d minutes</td></tr>
                          <tr><td style="color:#64748b;font-weight:600;">Status</td><td><span style="display:inline-block;padding:3px 10px;border-radius:999px;background:#eef2ff;color:#4338ca;font-weight:700;font-size:11px;">%s</span></td></tr>
                        </table>
                        <div style="text-align:center;margin:28px 0 8px 0;">
                          <a href="%s" style="display:inline-block;background:#4f46e5;color:#ffffff;text-decoration:none;padding:12px 28px;border-radius:10px;font-weight:700;font-size:14px;">%s</a>
                        </div>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:16px 32px;background:#f8fafc;border-top:1px solid #e2e8f0;font-size:11px;color:#64748b;text-align:center;">
                        SkillLedger Peer-to-Peer Mentorship Platform • Booking Ref: %s
                      </td>
                    </tr>
                  </table>
                </td></tr>
              </table>
            </body>
            </html>
            """.formatted(
                esc(heading),
                esc(recipient.getFullName()),
                introHtml,
                esc(session.getBookingReference()),
                esc(session.getMentor().getFullName()),
                esc(session.getLearner().getFullName()),
                esc(session.getSkill().getName()),
                topic,
                esc(scheduledTime),
                session.getDurationMinutes(),
                esc(session.getStatus().name()),
                esc(ctaUrl),
                esc(ctaLabel),
                esc(session.getBookingReference())
        );
    }

    private String formatInstant(Instant instant, String timezone) {
        if (instant == null) return "TBD";
        ZoneId zone;
        try {
            zone = ZoneId.of(timezone != null && !timezone.isBlank() ? timezone : "UTC");
        } catch (Exception e) {
            zone = ZoneId.of("UTC");
        }
        return DATE_TIME_FMT.format(instant.atZone(zone));
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
