
package com.payshield.investigation.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.payshield.investigation.Entity.InvestigationCase;
import com.payshield.investigation.Enums.CaseStatus;
import com.payshield.investigation.Enums.RiskCategory;

public interface InvestigationCaseRepository
        extends JpaRepository<InvestigationCase, UUID>,
                JpaSpecificationExecutor<InvestigationCase> {

    Optional<InvestigationCase> findByAlert_Id(UUID alertId);

    @EntityGraph(attributePaths = {"alert"})
    @Override
    Page<InvestigationCase> findAll(
            org.springframework.data.jpa.domain.Specification<InvestigationCase> specification,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"alert"})
    @Override
    Optional<InvestigationCase> findById(UUID id);

    List<InvestigationCase> findByAssignedToAndStatus(
            UUID assignedTo,
            CaseStatus status
    );

    boolean existsByAlert_Id(UUID alertId);

    // Dashboard: number of cases in each status.
    @Query("""
            SELECT c.status AS status,
                   COUNT(c) AS total
            FROM InvestigationCase c
            GROUP BY c.status
            """)
    List<StatusCountProjection> countCasesByStatus();

    // Dashboard: active cases grouped by risk category.
    @Query("""
            SELECT c.alert.riskCategory AS category,
                   COUNT(c) AS total
            FROM InvestigationCase c
            WHERE c.status IN :activeStatuses
            GROUP BY c.alert.riskCategory
            """)
    List<CategoryCountProjection> countActiveCasesByCategory(
            @Param("activeStatuses") List<CaseStatus> activeStatuses
    );

    long countByStatusAndAssignedToIsNull(CaseStatus status);

    long countByAssignedToAndStatusIn(
            UUID assignedTo,
            List<CaseStatus> activeStatuses
    );

    interface StatusCountProjection {
        CaseStatus getStatus();
        long getTotal();
    }

    interface CategoryCountProjection {
        RiskCategory getCategory();
        long getTotal();
    }
}
