package com.skilledger.acse;

import com.skilledger.exception.InsufficientCreditsException;
import com.skilledger.model.*;
import com.skilledger.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * ACSE Credit Reservation Service (P5)
 *
 * Enforces atomicity for all credit state transitions:
 *   AVAILABLE -> RESERVED (booking confirmation)
 *   RESERVED  -> AVAILABLE (cancellation rollback)
 *   RESERVED  -> SETTLED   (session completion)
 */
@Service
public class AcseCreditReservationService {

    private static final Logger log = LoggerFactory.getLogger(AcseCreditReservationService.class);

    private final CreditAccountRepository creditAccountRepository;
    private final CreditReservationRepository creditReservationRepository;
    private final LedgerTransactionRepository ledgerTransactionRepository;

    public AcseCreditReservationService(CreditAccountRepository creditAccountRepository,
                                        CreditReservationRepository creditReservationRepository,
                                        LedgerTransactionRepository ledgerTransactionRepository) {
        this.creditAccountRepository = creditAccountRepository;
        this.creditReservationRepository = creditReservationRepository;
        this.ledgerTransactionRepository = ledgerTransactionRepository;
    }

    /**
     * Atomically moves `amount` credits from available_credits to reserved_credits.
     * Rolls back completely if balance is insufficient or any operation fails.
     */
    @Transactional(rollbackFor = Exception.class)
    public CreditReservation reserveCredits(User learner, UUID sessionId, int amount) {
        log.debug("ACSE-Credit: Reserving {} credits for learner={}, session={}", amount, learner.getId(), sessionId);

        // Pessimistic lock to prevent concurrent over-drafts
        CreditAccount account = creditAccountRepository.findByUserIdForUpdate(learner.getId())
                .orElseThrow(() -> new RuntimeException("Credit account not found for user: " + learner.getId()));

        if (account.getAvailableCredits() < amount) {
            throw new InsufficientCreditsException(account.getAvailableCredits(), amount);
        }

        account.setAvailableCredits(account.getAvailableCredits() - amount);
        account.setReservedCredits(account.getReservedCredits() + amount);
        creditAccountRepository.save(account);

        CreditReservation reservation = new CreditReservation(
                sessionId, learner, amount, CreditReservation.ReservationStatus.RESERVED);
        CreditReservation saved = creditReservationRepository.save(reservation);

        log.info("ACSE-Credit: Reserved {} credits. available={}, reserved={}", 
                 amount, account.getAvailableCredits(), account.getReservedCredits());
        return saved;
    }

    /**
     * Atomically returns reserved credits to available — called on cancellation or booking failure.
     */
    @Transactional(rollbackFor = Exception.class)
    public void releaseCredits(UUID sessionId) {
        CreditReservation reservation = creditReservationRepository.findBySessionId(sessionId)
                .orElse(null);
        if (reservation == null || reservation.getStatus() != CreditReservation.ReservationStatus.RESERVED) {
            log.warn("ACSE-Credit: No RESERVED credit reservation found for session={}", sessionId);
            return;
        }

        CreditAccount account = creditAccountRepository.findByUserIdForUpdate(reservation.getUser().getId())
                .orElseThrow();

        account.setReservedCredits(account.getReservedCredits() - reservation.getAmount());
        account.setAvailableCredits(account.getAvailableCredits() + reservation.getAmount());
        creditAccountRepository.save(account);

        reservation.setStatus(CreditReservation.ReservationStatus.RELEASED);
        reservation.setReleasedAt(Instant.now());
        creditReservationRepository.save(reservation);

        // Record refund ledger entry
        String refundTxId = "REFUND-" + sessionId.toString();
        if (!ledgerTransactionRepository.existsByTransactionId(refundTxId)) {
            LedgerTransaction refundTx = new LedgerTransaction(
                    refundTxId, reservation.getUser(), sessionId,
                    LedgerTransaction.TransactionType.REFUND, reservation.getAmount(),
                    account.getAvailableCredits(),
                    "Session cancelled: Refunded " + reservation.getAmount() + " reserved credit(s)"
            );
            ledgerTransactionRepository.save(refundTx);
        }

        log.info("ACSE-Credit: Released {} credits back with REFUND transaction log. session={}", reservation.getAmount(), sessionId);
    }

    /**
     * Idempotent Credit Settlement — called on session completion.
     *
     * Uses insert-first pattern: a unique transactionId constraint prevents double-settlement.
     * If transactionId already exists in ledger, returns the existing record with no credit movement.
     */
    @Transactional(rollbackFor = Exception.class)
    public List<LedgerTransaction> settleSession(Session session, String transactionId) {
        // Idempotency check — if already settled, return existing transactions
        if (ledgerTransactionRepository.existsByTransactionId(transactionId + "-LEARNER")) {
            log.info("ACSE-Credit: Duplicate settlement detected for txnId={}. Returning existing.", transactionId);
            return ledgerTransactionRepository.findBySessionId(session.getId());
        }

        CreditReservation reservation = creditReservationRepository.findBySessionId(session.getId())
                .orElseThrow(() -> new RuntimeException("No credit reservation found for session: " + session.getId()));

        if (reservation.getStatus() != CreditReservation.ReservationStatus.RESERVED) {
            throw new com.skilledger.exception.InvalidOperationException(
                    "Session credits are not in RESERVED state. Current state: " + reservation.getStatus());
        }

        User learner = reservation.getUser();
        User mentor = session.getMentor();
        int amount = reservation.getAmount();

        // Debit learner reserved balance
        CreditAccount learnerAccount = creditAccountRepository.findByUserIdForUpdate(learner.getId()).orElseThrow();
        learnerAccount.setReservedCredits(learnerAccount.getReservedCredits() - amount);
        creditAccountRepository.save(learnerAccount);

        // Credit mentor available balance
        CreditAccount mentorAccount = creditAccountRepository.findByUserIdForUpdate(mentor.getId()).orElseThrow();
        mentorAccount.setAvailableCredits(mentorAccount.getAvailableCredits() + amount);
        creditAccountRepository.save(mentorAccount);

        // Mark reservation as SETTLED
        reservation.setStatus(CreditReservation.ReservationStatus.SETTLED);
        reservation.setSettledAt(Instant.now());
        creditReservationRepository.save(reservation);

        // Create two ledger entries (learner SPENT, mentor EARNED)
        LedgerTransaction learnerTx = new LedgerTransaction(
                transactionId + "-LEARNER", learner, session.getId(),
                LedgerTransaction.TransactionType.SPENT, -amount,
                learnerAccount.getAvailableCredits(),
                "Session completed: Learning " + session.getSkill().getName() + " with " + mentor.getFullName()
        );

        LedgerTransaction mentorTx = new LedgerTransaction(
                transactionId + "-MENTOR", mentor, session.getId(),
                LedgerTransaction.TransactionType.EARNED, amount,
                mentorAccount.getAvailableCredits(),
                "Session completed: Teaching " + session.getSkill().getName() + " to " + learner.getFullName()
        );

        List<LedgerTransaction> saved = ledgerTransactionRepository.saveAll(List.of(learnerTx, mentorTx));
        log.info("ACSE-Credit: Settlement complete. txnId={}, amount={}", transactionId, amount);
        return saved;
    }
}
