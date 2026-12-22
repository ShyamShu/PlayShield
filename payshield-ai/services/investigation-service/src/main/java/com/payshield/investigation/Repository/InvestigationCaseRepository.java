package com.payshield.investigation.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.investigation.Entity.InvestigationCase;

public interface InvestigationCaseRepository
        extends JpaRepository<InvestigationCase, UUID> {

    Optional<InvestigationCase> findByAlert_Id(UUID alertId);

    Page<InvestigationCase> findByStatus(String status, Pageable pageable);

    Page<InvestigationCase> findByAssignedTo(UUID assignedTo, Pageable pageable);

    List<InvestigationCase> findByAssignedToAndStatus(
            UUID assignedTo,
            String status
    );

    boolean existsByAlert_Id(UUID alertId);
}