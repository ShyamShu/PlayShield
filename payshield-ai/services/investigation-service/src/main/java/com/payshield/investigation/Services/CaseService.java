
package com.payshield.investigation.Services;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.payshield.investigation.DTO.Response.AlertEvidenceResponse;
import com.payshield.investigation.DTO.Response.AnalystNoteResponse;
import com.payshield.investigation.DTO.Response.AuditEventResponse;
import com.payshield.investigation.DTO.Response.CaseDetailResponse;
import com.payshield.investigation.DTO.Response.CaseResponse;
import com.payshield.investigation.DTO.Response.CategoryCountResponse;
import com.payshield.investigation.DTO.Response.InvestigationDashboardResponse;
import com.payshield.investigation.DTO.Response.PageResponse;
import com.payshield.investigation.DTO.Response.StatusCountResponse;
import com.payshield.investigation.Entity.AnalystNote;
import com.payshield.investigation.Entity.AuditEvent;
import com.payshield.investigation.Entity.InvestigationCase;
import com.payshield.investigation.Enums.CaseStatus;
import com.payshield.investigation.Enums.RiskCategory;
import com.payshield.investigation.Exceptions.casefile.CaseNotFoundException;
import com.payshield.investigation.Repository.AnalystNoteRepository;
import com.payshield.investigation.Repository.AuditEventRepository;
import com.payshield.investigation.Repository.InvestigationCaseRepository;
import com.payshield.investigation.Specifications.CaseSpecifications;

@Service
public class CaseService {

    private final InvestigationCaseRepository caseRepository;
    private final AnalystNoteRepository analystNoteRepository;
    private final AuditEventRepository auditEventRepository;

    @Value("${payshield.investigation.max-page-size:100}")
    private int maxPageSize;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt",
            "updatedAt",
            "status",
            "alert.riskScore",
            "alert.riskCategory"
    );

    private static final List<CaseStatus> ACTIVE_CASE_STATUSES =
            List.of(
                    CaseStatus.OPEN,
                    CaseStatus.IN_REVIEW,
                    CaseStatus.ESCALATED
            );

    public CaseService(
            InvestigationCaseRepository caseRepository,
            AnalystNoteRepository analystNoteRepository,
            AuditEventRepository auditEventRepository) {

        this.caseRepository = caseRepository;
        this.analystNoteRepository = analystNoteRepository;
        this.auditEventRepository = auditEventRepository;
    }

    // =========================================================
    // 1. GET ALL CASES
    // =========================================================

    @Transactional(readOnly = true)
    public PageResponse<CaseResponse> getCases(
            CaseStatus status,
            RiskCategory category,
            String customerRef,
            UUID assignedTo,
            boolean mine,
            boolean unassigned,
            Instant from,
            Instant to,
            int page,
            int size,
            String sortBy,
            String direction,
            Authentication authentication) {

        validateDateRange(from, to);

        UUID effectiveAssignedTo = resolveAssignee(
                assignedTo,
                mine,
                unassigned,
                authentication
        );

        Pageable pageable = createPageable(
                page,
                size,
                sortBy,
                direction
        );

        Specification<InvestigationCase> specification =
                CaseSpecifications.hasStatus(status)
                        .and(CaseSpecifications.hasCategory(category))
                        .and(CaseSpecifications.hasCustomerRef(customerRef))
                        .and(CaseSpecifications.assignedTo(effectiveAssignedTo))
                        .and(CaseSpecifications.unassigned(unassigned))
                        .and(CaseSpecifications.createdFrom(from))
                        .and(CaseSpecifications.createdTo(to));

        Page<CaseResponse> result = caseRepository
                .findAll(specification, pageable)
                .map(this::toCaseResponse);

        return toPageResponse(result);
    }

    // =========================================================
    // 2. GET CASE BY ID
    // =========================================================

    @Transactional(readOnly = true)
    public CaseDetailResponse getCaseById(UUID caseId) {

        InvestigationCase investigationCase = findCaseById(caseId);

        return toCaseDetailResponse(investigationCase);
    }

    // =========================================================
    // 3. GET CASE NOTES
    // =========================================================

    @Transactional(readOnly = true)
    public PageResponse<AnalystNoteResponse> getCaseNotes(
            UUID caseId,
            int page,
            int size) {

        validateCaseExists(caseId);

        Pageable pageable = createNotesPageable(page, size);

        Page<AnalystNoteResponse> result = analystNoteRepository
                .findByInvestigationCase_IdOrderByCreatedAtAsc(
                        caseId,
                        pageable
                )
                .map(this::toAnalystNoteResponse);

        return toPageResponse(result);
    }

    // =========================================================
    // 4. GET CASE AUDIT HISTORY
    // =========================================================

    @Transactional(readOnly = true)
    public PageResponse<AuditEventResponse> getCaseAudit(
            UUID caseId,
            int page,
            int size,
            Authentication authentication) {

        InvestigationCase investigationCase = findCaseById(caseId);

        validateAuditAccess(investigationCase, authentication);

        Pageable pageable = createAuditPageable(page, size);

        Page<AuditEventResponse> result = auditEventRepository
                .findByInvestigationCase_IdOrderByOccurredAtAsc(
                        caseId,
                        pageable
                )
                .map(this::toAuditEventResponse);

        return toPageResponse(result);
    }

    // =========================================================
    // 5. INVESTIGATION DASHBOARD
    // =========================================================

    @Transactional(readOnly = true)
    public InvestigationDashboardResponse getDashboard(
            Authentication authentication) {

        UUID currentUserId = getAuthenticatedUserId(authentication);

        // Cases grouped by status
        List<StatusCountResponse> statusCounts =
                caseRepository.countCasesByStatus()
                        .stream()
                        .map(item -> new StatusCountResponse(
                                item.getStatus(),
                                item.getTotal()
                        ))
                        .toList();

        // Active cases grouped by risk category
        List<CategoryCountResponse> categoryCounts =
                caseRepository.countActiveCasesByCategory(
                                ACTIVE_CASE_STATUSES
                        )
                        .stream()
                        .map(item -> new CategoryCountResponse(
                                item.getCategory(),
                                item.getTotal()
                        ))
                        .toList();

        // Unassigned OPEN cases
        long unassignedOpenCases =
                caseRepository.countByStatusAndAssignedToIsNull(
                        CaseStatus.OPEN
                );

        // Active cases assigned to logged-in user
        long myActiveCases =
                caseRepository.countByAssignedToAndStatusIn(
                        currentUserId,
                        ACTIVE_CASE_STATUSES
                );

        return new InvestigationDashboardResponse(
                statusCounts,
                categoryCounts,
                unassignedOpenCases,
                myActiveCases
        );
    }

    // =========================================================
    // ASSIGNEE RESOLUTION
    // =========================================================

    private UUID resolveAssignee(
            UUID assignedTo,
            boolean mine,
            boolean unassigned,
            Authentication authentication) {

        if (mine && unassigned) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "'mine' and 'unassigned' cannot both be true"
            );
        }

        if (unassigned && assignedTo != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "'assignedTo' and 'unassigned' cannot be used together"
            );
        }

        if (!mine) {
            return assignedTo;
        }

        UUID currentUserId = getAuthenticatedUserId(authentication);

        if (assignedTo != null && !assignedTo.equals(currentUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "'assignedTo' conflicts with 'mine=true'"
            );
        }

        return currentUserId;
    }

    // =========================================================
    // AUDIT ACCESS CONTROL
    // =========================================================

    private void validateAuditAccess(
            InvestigationCase investigationCase,
            Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        boolean isAdminOrAuditor = hasAuthority(
                authentication,
                "ROLE_ADMIN",
                "ROLE_AUDITOR"
        );

        if (isAdminOrAuditor) {
            return;
        }

        boolean isAnalyst = hasAuthority(
                authentication,
                "ROLE_ANALYST"
        );

        if (!isAnalyst) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to access case audit history"
            );
        }

        UUID currentUserId = getAuthenticatedUserId(authentication);

        if (!currentUserId.equals(investigationCase.getAssignedTo())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Analysts can only access audit history of their assigned cases"
            );
        }
    }

    private boolean hasAuthority(
            Authentication authentication,
            String... expectedAuthorities) {

        return authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority ->
                        List.of(expectedAuthorities).contains(authority)
                );
    }

    // =========================================================
    // AUTHENTICATED USER UUID
    // =========================================================

    private UUID getAuthenticatedUserId(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user could not be identified"
            );
        }

        try {
            return UUID.fromString(authentication.getName());

        } catch (IllegalArgumentException exception) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "JWT subject is not a valid user UUID"
            );
        }
    }

    // =========================================================
    // CASE LOOKUP
    // =========================================================

    private InvestigationCase findCaseById(UUID caseId) {

        return caseRepository.findById(caseId)
                .orElseThrow(() -> new CaseNotFoundException(
                        "Investigation case not found with ID: " + caseId
                ));
    }

    private void validateCaseExists(UUID caseId) {

        if (!caseRepository.existsById(caseId)) {
            throw new CaseNotFoundException(
                    "Investigation case not found with ID: " + caseId
            );
        }
    }

    // =========================================================
    // PAGINATION
    // =========================================================

    private Pageable createPageable(
            int page,
            int size,
            String sortBy,
            String direction) {

        validatePagination(page, size);

        String field = (sortBy == null || sortBy.isBlank())
                ? "createdAt"
                : sortBy.trim();

        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sort field: " + field
            );
        }

        Sort.Direction sortDirection;

        try {
            sortDirection = (direction == null || direction.isBlank())
                    ? Sort.Direction.DESC
                    : Sort.Direction.fromString(direction);

        } catch (IllegalArgumentException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Direction must be ASC or DESC"
            );
        }

        Sort sort = Sort.by(sortDirection, field)
                .and(Sort.by(Sort.Direction.DESC, "id"));

        return PageRequest.of(page, size, sort);
    }

    private Pageable createNotesPageable(int page, int size) {

        validatePagination(page, size);

        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.asc("createdAt"),
                        Sort.Order.asc("id")
                )
        );
    }

    private Pageable createAuditPageable(int page, int size) {

        validatePagination(page, size);

        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.asc("occurredAt"),
                        Sort.Order.asc("id")
                )
        );
    }

    private void validatePagination(int page, int size) {

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be zero or greater"
            );
        }

        if (size <= 0 || size > maxPageSize) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and " + maxPageSize
            );
        }
    }

    private void validateDateRange(Instant from, Instant to) {

        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "'from' must not be after 'to'"
            );
        }
    }

    // =========================================================
    // ENTITY TO DTO MAPPERS
    // =========================================================

    private CaseResponse toCaseResponse(
            InvestigationCase investigationCase) {

        var alert = investigationCase.getAlert();

        return new CaseResponse(
                investigationCase.getId(),
                alert.getId(),
                alert.getTransactionId(),
                alert.getCustomerRef(),
                alert.getRiskScore(),
                alert.getRiskCategory(),
                investigationCase.getStatus(),
                investigationCase.getAssignedTo(),
                investigationCase.getVersion(),
                investigationCase.getCreatedAt(),
                investigationCase.getUpdatedAt(),
                investigationCase.getResolvedAt(),
                investigationCase.getClosedAt()
        );
    }

    private CaseDetailResponse toCaseDetailResponse(
            InvestigationCase investigationCase) {

        var alert = investigationCase.getAlert();

        AlertEvidenceResponse alertEvidence =
                new AlertEvidenceResponse(
                        alert.getId(),
                        alert.getTransactionId(),
                        alert.getRiskResultId(),
                        alert.getSourceEventId(),
                        alert.getCustomerRef(),
                        alert.getRiskScore(),
                        alert.getRiskCategory(),
                        alert.getRulesetVersion(),
                        alert.getTransactionSnapshot(),
                        alert.getTriggeredRules(),
                        alert.getLimitations(),
                        alert.getEvaluatedAt(),
                        alert.getCorrelationId(),
                        alert.getCreatedAt()
                );

        return new CaseDetailResponse(
                investigationCase.getId(),
                investigationCase.getStatus(),
                investigationCase.getOutcome(),
                investigationCase.getAssignedTo(),
                investigationCase.getVersion(),
                investigationCase.getCreatedAt(),
                investigationCase.getUpdatedAt(),
                investigationCase.getResolvedAt(),
                investigationCase.getClosedAt(),
                alertEvidence
        );
    }

    private AnalystNoteResponse toAnalystNoteResponse(
            AnalystNote note) {

        return new AnalystNoteResponse(
                note.getId(),
                note.getInvestigationCase().getId(),
                note.getAuthorId(),
                note.getBody(),
                note.getCreatedAt()
        );
    }

    private AuditEventResponse toAuditEventResponse(
            AuditEvent event) {

        return new AuditEventResponse(
                event.getId(),
                event.getInvestigationCase().getId(),
                event.getActorId(),
                event.getActorType(),
                event.getAction(),
                event.getDetails(),
                event.getCorrelationId(),
                event.getOccurredAt()
        );
    }

    // =========================================================
    // GENERIC PAGE RESPONSE
    // =========================================================

    private <T> PageResponse<T> toPageResponse(Page<T> result) {

        return new PageResponse<>(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast()
        );
    }
}
