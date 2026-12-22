package com.payshield.investigation.Repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.investigation.Entity.AuditEvent;

public interface AuditEventRepository
        extends JpaRepository<AuditEvent, UUID> {

    List<AuditEvent> findByInvestigationCase_IdOrderByOccurredAtAsc(
            UUID caseId
    );

    List<AuditEvent> findByActorId(UUID actorId);
}