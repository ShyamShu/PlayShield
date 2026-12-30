
package com.payshield.investigation.Repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.payshield.investigation.Entity.Alert;

public interface AlertRepository
        extends JpaRepository<Alert, UUID>,
                JpaSpecificationExecutor<Alert> {

    Optional<Alert> findByTransactionId(UUID transactionId);

    Optional<Alert> findBySourceEventId(UUID sourceEventId);

    boolean existsByTransactionId(UUID transactionId);

    boolean existsBySourceEventId(UUID sourceEventId);

    @Override
    Page<Alert> findAll(Pageable pageable);
}
