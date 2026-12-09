package com.skilledger.repository;

import com.skilledger.model.EmailLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmailLogRepository extends JpaRepository<EmailLog, UUID> {
    Optional<EmailLog> findByIdempotencyKey(String idempotencyKey);
    boolean existsByIdempotencyKey(String idempotencyKey);
    List<EmailLog> findByStatusAndRetryCountLessThan(EmailLog.DeliveryStatus status, int maxRetries);
    List<EmailLog> findBySessionIdOrderByCreatedAtDesc(UUID sessionId);
}
