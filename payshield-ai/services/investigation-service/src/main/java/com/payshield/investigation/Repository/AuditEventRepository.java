
package com.payshield.investigation.Repository;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.investigation.Entity.AuditEvent;

public interface AuditEventRepository
        extends JpaRepository<AuditEvent, UUID> {

    Page<AuditEvent>
    findByInvestigationCase_IdOrderByOccurredAtAsc(
            UUID caseId,
            Pageable pageable
    );
}
