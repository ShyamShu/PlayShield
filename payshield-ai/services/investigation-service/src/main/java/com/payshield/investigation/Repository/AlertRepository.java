package com.payshield.investigation.Repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.investigation.Entity.Alert;

public interface AlertRepository extends JpaRepository<Alert, UUID> {

    Optional<Alert> findByTransactionId(UUID transactionId);

    Optional<Alert> findBySourceEventId(UUID sourceEventId);

    boolean existsByTransactionId(UUID transactionId);

    boolean existsBySourceEventId(UUID sourceEventId);
}