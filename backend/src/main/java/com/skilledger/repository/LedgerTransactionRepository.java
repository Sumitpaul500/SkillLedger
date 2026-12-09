package com.skilledger.repository;

import com.skilledger.model.LedgerTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LedgerTransactionRepository extends JpaRepository<LedgerTransaction, UUID> {
    Optional<LedgerTransaction> findByTransactionId(String transactionId);
    boolean existsByTransactionId(String transactionId);
    List<LedgerTransaction> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<LedgerTransaction> findBySessionId(UUID sessionId);
}
