package com.payshield.investigation.Repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.investigation.Entity.CaseAssignment;

public interface CaseAssignmentRepository
        extends JpaRepository<CaseAssignment, UUID> {

    List<CaseAssignment> findByInvestigationCase_IdOrderByAssignedAtDesc(
            UUID caseId
    );

    List<CaseAssignment> findByAssigneeId(UUID assigneeId);
}