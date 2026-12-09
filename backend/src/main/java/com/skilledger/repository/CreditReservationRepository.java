package com.skilledger.repository;

import com.skilledger.model.CreditReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CreditReservationRepository extends JpaRepository<CreditReservation, UUID> {
    Optional<CreditReservation> findBySessionId(UUID sessionId);
    List<CreditReservation> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<CreditReservation> findByUserIdAndStatus(UUID userId, CreditReservation.ReservationStatus status);
}
