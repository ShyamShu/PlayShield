package com.payshield.investigation.Repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.investigation.Entity.AnalystNote;

public interface AnalystNoteRepository
        extends JpaRepository<AnalystNote, UUID> {

    List<AnalystNote> findByInvestigationCase_IdOrderByCreatedAtAsc(
            UUID caseId
    );
}