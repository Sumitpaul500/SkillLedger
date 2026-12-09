package com.skilledger.exception;

import com.skilledger.common.ApiResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("RESOURCE_NOT_FOUND", ex.getMessage()));
    }

    @ExceptionHandler(SlotConflictException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleSlotConflict(SlotConflictException ex) {
        Map<String, String> details = new HashMap<>();
        if (ex.getMentorId() != null) details.put("mentorId", ex.getMentorId());
        if (ex.getStartTime() != null) details.put("startTime", ex.getStartTime());
        if (ex.getEndTime() != null) details.put("endTime", ex.getEndTime());

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("SLOT_CONFLICT", ex.getMessage(), details));
    }

    @ExceptionHandler(InsufficientCreditsException.class)
    public ResponseEntity<ApiResponse<Map<String, Integer>>> handleInsufficientCredits(InsufficientCreditsException ex) {
        Map<String, Integer> details = new HashMap<>();
        details.put("available", ex.getAvailable());
        details.put("requested", ex.getRequested());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("INSUFFICIENT_CREDITS", ex.getMessage(), details));
    }

    @ExceptionHandler(DuplicateSettlementException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleDuplicateSettlement(DuplicateSettlementException ex) {
        Map<String, String> details = new HashMap<>();
        details.put("transactionId", ex.getTransactionId());

        return ResponseEntity
                .status(HttpStatus.OK) // Idempotent 200 OK with duplicate notice
                .body(ApiResponse.ok("DUPLICATE_SETTLEMENT_PROCESSED", null));
    }

    @ExceptionHandler(InvalidOperationException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidOperation(InvalidOperationException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("INVALID_OPERATION", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }
        String summary = String.join("; ", errors.values());
        if (summary.isBlank()) summary = "Invalid request body";
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("VALIDATION_FAILED", summary, errors));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error("INVALID_CREDENTIALS", "Invalid email or password"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error("ACCESS_DENIED", "You do not have permission to perform this action"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("DATABASE_CONSTRAINT_VIOLATION", "The operation conflicted with an existing database record"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneral(Exception ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("INTERNAL_SERVER_ERROR", "An unexpected error occurred: " + ex.getMessage()));
    }
}
