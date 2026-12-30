
package com.payshield.investigation.Repository;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.investigation.Entity.AnalystNote;

public interface AnalystNoteRepository
        extends JpaRepository<AnalystNote, UUID> {

    Page<AnalystNote>
    findByInvestigationCase_IdOrderByCreatedAtAsc(
            UUID caseId,
            Pageable pageable
    );
}
