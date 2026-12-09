package com.skilledger.session;

import com.skilledger.common.ApiResponse;
import com.skilledger.model.LedgerTransaction;
import com.skilledger.model.Session;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    private String getEmail(Authentication auth) {
        return ((UserDetails) auth.getPrincipal()).getUsername();
    }

    @PostMapping("/request")
    public ResponseEntity<ApiResponse<Session>> requestSession(
            @Valid @RequestBody BookingRequest request,
            Authentication auth) {
        Session session = sessionService.requestSession(request, getEmail(auth));
        return ResponseEntity.ok(ApiResponse.ok("Session request sent to mentor (Status: PENDING)", session));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<Session>>> getMySessions(Authentication auth) {
        List<Session> sessions = sessionService.getMySessions(getEmail(auth));
        return ResponseEntity.ok(ApiResponse.ok(sessions));
    }

    @GetMapping("/incoming")
    public ResponseEntity<ApiResponse<List<Session>>> getIncomingRequests(Authentication auth) {
        List<Session> sessions = sessionService.getIncomingRequests(getEmail(auth));
        return ResponseEntity.ok(ApiResponse.ok(sessions));
    }

    @PostMapping("/{sessionId}/accept")
    public ResponseEntity<ApiResponse<Session>> acceptRequest(
            @PathVariable UUID sessionId,
            @RequestBody(required = false) Map<String, String> body,
            Authentication auth) {
        String responseNotes = body != null ? body.get("responseNotes") : null;
        Session session = sessionService.acceptSessionRequest(sessionId, getEmail(auth), responseNotes);
        return ResponseEntity.ok(ApiResponse.ok("Session request accepted! Slot and credits locked via ACSE Engine.", session));
    }

    @PostMapping("/{sessionId}/reject")
    public ResponseEntity<ApiResponse<Session>> rejectRequest(
            @PathVariable UUID sessionId,
            @RequestBody(required = false) Map<String, String> body,
            Authentication auth) {
        String responseNotes = body != null ? body.get("responseNotes") : null;
        Session session = sessionService.rejectSessionRequest(sessionId, getEmail(auth), responseNotes);
        return ResponseEntity.ok(ApiResponse.ok("Session request declined.", session));
    }

    @PostMapping("/{sessionId}/cancel")
    public ResponseEntity<ApiResponse<Session>> cancelSession(
            @PathVariable UUID sessionId,
            Authentication auth) {
        Session session = sessionService.cancelSession(sessionId, getEmail(auth));
        return ResponseEntity.ok(ApiResponse.ok("Session cancelled and any reserved credits refunded to learner.", session));
    }

    @PostMapping("/{sessionId}/complete")
    public ResponseEntity<ApiResponse<List<LedgerTransaction>>> completeSession(
            @PathVariable UUID sessionId,
            Authentication auth) {
        List<LedgerTransaction> transactions = sessionService.completeAndSettle(sessionId, getEmail(auth));
        return ResponseEntity.ok(ApiResponse.ok("Session completed and credits settled", transactions));
    }

    @PostMapping("/{sessionId}/reschedule")
    public ResponseEntity<ApiResponse<Session>> requestReschedule(
            @PathVariable UUID sessionId,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        java.time.Instant newStart = java.time.Instant.parse(body.get("startTime"));
        java.time.Instant newEnd = java.time.Instant.parse(body.get("endTime"));
        String reason = body.get("reason");
        Session session = sessionService.requestReschedule(sessionId, getEmail(auth), newStart, newEnd, reason);
        return ResponseEntity.ok(ApiResponse.ok("Reschedule request sent to the other participant.", session));
    }

    @PostMapping("/{sessionId}/reschedule/accept")
    public ResponseEntity<ApiResponse<Session>> acceptReschedule(
            @PathVariable UUID sessionId,
            Authentication auth) {
        Session session = sessionService.acceptReschedule(sessionId, getEmail(auth));
        return ResponseEntity.ok(ApiResponse.ok("Reschedule accepted and schedule updated.", session));
    }

    @PostMapping("/{sessionId}/reschedule/decline")
    public ResponseEntity<ApiResponse<Session>> declineReschedule(
            @PathVariable UUID sessionId,
            Authentication auth) {
        Session session = sessionService.declineReschedule(sessionId, getEmail(auth));
        return ResponseEntity.ok(ApiResponse.ok("Reschedule declined; original schedule restored.", session));
    }

    @GetMapping("/{sessionId}/join")
    public ResponseEntity<ApiResponse<Map<String, Object>>> joinVideoSession(
            @PathVariable UUID sessionId,
            Authentication auth) {
        Map<String, Object> joinDetails = sessionService.joinVideoSession(sessionId, getEmail(auth));
        return ResponseEntity.ok(ApiResponse.ok("Authorized to join video session", joinDetails));
    }
}
