
package com.payshield.investigation.Services;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.payshield.investigation.Config.InvestigationProperties;
import com.payshield.investigation.Config.KafkaTopicProperties;
import com.payshield.investigation.DTO.Request.AddNoteRequest;
import com.payshield.investigation.DTO.Request.CaseActionRequest;
import com.payshield.investigation.DTO.Request.ClaimCaseRequest;
import com.payshield.investigation.DTO.Request.CloseCaseRequest;
import com.payshield.investigation.DTO.Request.InvestigationUpdatedEvent;
import com.payshield.investigation.DTO.Request.InvestigationUpdatedPayload;
import com.payshield.investigation.DTO.Request.ResolveCaseRequest;
import com.payshield.investigation.DTO.Response.AssignedAnalystResponse;
import com.payshield.investigation.DTO.Response.CaseWorkflowResponse;
import com.payshield.investigation.DTO.Response.IdentityUserSummaryResponse;
import com.payshield.investigation.Entity.AnalystNote;
import com.payshield.investigation.Entity.AuditEvent;
import com.payshield.investigation.Entity.CaseStateMachine;
import com.payshield.investigation.Entity.InvestigationCase;
import com.payshield.investigation.Entity.OutboxEvent;
import com.payshield.investigation.Enums.ActorType;
import com.payshield.investigation.Enums.AuditAction;
import com.payshield.investigation.Exceptions.casefile.CaseNotFoundException;
import com.payshield.investigation.Exceptions.casefile.ConcurrentCaseModificationException;
import com.payshield.investigation.Repository.InvestigationCaseRepository;
import com.payshield.investigation.Repository.OutboxEventRepository;
import com.payshield.investigation.Security.CurrentUser;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import tools.jackson.databind.ObjectMapper;

@Service
public class CaseWorkflowService {

    private final InvestigationCaseRepository caseRepository;
    private final OutboxEventRepository outboxRepository;

    private final InvestigationProperties investigationProperties;
    private final KafkaTopicProperties kafkaTopicProperties;
    private final ObjectMapper objectMapper;
    private final IdentityServiceClient identityServiceClient;

    @PersistenceContext
    private EntityManager entityManager;

    private final CaseStateMachine stateMachine = new CaseStateMachine();

    public CaseWorkflowService(
            InvestigationCaseRepository caseRepository,
            OutboxEventRepository outboxRepository,
            InvestigationProperties investigationProperties,
            KafkaTopicProperties kafkaTopicProperties,
            ObjectMapper objectMapper,
            IdentityServiceClient identityServiceClient) {

        this.caseRepository = caseRepository;
        this.outboxRepository = outboxRepository;
        this.investigationProperties = investigationProperties;
        this.kafkaTopicProperties = kafkaTopicProperties;
        this.objectMapper = objectMapper;
        this.identityServiceClient = identityServiceClient;
    }

    // =========================================================
    // CLAIM
    // OPEN -> IN_REVIEW
    // ANALYST only
    // =========================================================

    @Transactional
    public CaseWorkflowResponse claim(
            UUID caseId,
            ClaimCaseRequest request,
            Authentication authentication) {

        CurrentUser actor = getCurrentUser(authentication);

        requireRole(actor, "ANALYST");

        InvestigationCase investigationCase = loadCase(caseId);

        checkVersion(investigationCase, request.expectedVersion());

        String fromStatus = investigationCase.getStatus().name();

        UUID previousAssignedTo = investigationCase.getAssignedTo();

        // Fetch analyst details from Identity Service.
        // This call happens only when a case is claimed.
        IdentityUserSummaryResponse analyst =
                identityServiceClient.getUserSummary(actor.id());

        // Ensure the returned profile belongs to the authenticated user.
        if (!actor.id().equals(analyst.id())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Identity Service returned an incorrect analyst profile"
            );
        }

        // Save analyst UUID and display name together.
        stateMachine.claim(
                investigationCase,
                analyst.id(),
                analyst.displayName()
        );

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_CLAIMED,
                null,
                null,
                null,
                null,
                previousAssignedTo
        );
    }

    // =========================================================
    // RELEASE
    // IN_REVIEW / ESCALATED -> OPEN
    // Assigned analyst OR ADMIN
    // =========================================================

    @Transactional
    public CaseWorkflowResponse release(
            UUID caseId,
            CaseActionRequest request,
            Authentication authentication) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        requireAssignedAnalystOrAdmin(investigationCase, actor);

        checkVersion(investigationCase, request.expectedVersion());

        String fromStatus = investigationCase.getStatus().name();

        UUID previousAssignedTo = investigationCase.getAssignedTo();

        stateMachine.release(investigationCase);

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_RELEASED,
                request.reason(),
                null,
                null,
                null,
                previousAssignedTo
        );
    }

    // =========================================================
    // ESCALATE
    // IN_REVIEW -> ESCALATED
    // Assigned analyst only
    // =========================================================

    @Transactional
    public CaseWorkflowResponse escalate(
            UUID caseId,
            CaseActionRequest request,
            Authentication authentication) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        requireAssignedAnalyst(investigationCase, actor);

        checkVersion(investigationCase, request.expectedVersion());

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.escalate(investigationCase);

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_ESCALATED,
                request.reason(),
                null,
                null,
                null,
                investigationCase.getAssignedTo()
        );
    }

    // =========================================================
    // DE-ESCALATE
    // ESCALATED -> IN_REVIEW
    // Assigned analyst only
    // =========================================================

    @Transactional
    public CaseWorkflowResponse deEscalate(
            UUID caseId,
            CaseActionRequest request,
            Authentication authentication) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        requireAssignedAnalyst(investigationCase, actor);

        checkVersion(investigationCase, request.expectedVersion());

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.deEscalate(investigationCase);

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_DE_ESCALATED,
                request.reason(),
                null,
                null,
                null,
                investigationCase.getAssignedTo()
        );
    }

    // =========================================================
    // RESOLVE
    // IN_REVIEW / ESCALATED -> RESOLVED
    // Assigned analyst only
    // =========================================================

    @Transactional
    public CaseWorkflowResponse resolve(
            UUID caseId,
            ResolveCaseRequest request,
            Authentication authentication) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        requireAssignedAnalyst(investigationCase, actor);

        checkVersion(investigationCase, request.expectedVersion());

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.resolve(
                investigationCase,
                request.outcome()
        );

        // Store resolution rationale as an analyst note.
        // Do not create a separate NOTE_ADDED audit event.
        AnalystNote rationaleNote = new AnalystNote(
                investigationCase,
                actor.id(),
                request.rationale()
        );

        entityManager.persist(rationaleNote);

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_RESOLVED,
                request.rationale(),
                request.outcome().name(),
                rationaleNote.getId(),
                request.rationale().length(),
                investigationCase.getAssignedTo()
        );
    }

    // =========================================================
    // CLOSE
    // RESOLVED -> CLOSED
    // Assigned analyst only
    // =========================================================

    @Transactional
    public CaseWorkflowResponse close(
            UUID caseId,
            CloseCaseRequest request,
            Authentication authentication) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        requireAssignedAnalyst(investigationCase, actor);

        checkVersion(investigationCase, request.expectedVersion());

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.close(investigationCase);

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_CLOSED,
                null,
                null,
                null,
                null,
                investigationCase.getAssignedTo()
        );
    }

    // =========================================================
    // REOPEN
    // RESOLVED -> IN_REVIEW
    // Existing assignee retained
    // =========================================================

    @Transactional
    public CaseWorkflowResponse reopen(
            UUID caseId,
            CaseActionRequest request,
            Authentication authentication) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        requireAssignedAnalyst(investigationCase, actor);

        checkVersion(investigationCase, request.expectedVersion());

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.reopen(investigationCase);

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_REOPENED,
                request.reason(),
                null,
                null,
                null,
                investigationCase.getAssignedTo()
        );
    }

    // =========================================================
    // ADD NOTE
    // IN_REVIEW / ESCALATED / RESOLVED
    // Assigned analyst only
    // =========================================================

    @Transactional
    public CaseWorkflowResponse addNote(
            UUID caseId,
            AddNoteRequest request,
            Authentication authentication) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        requireAssignedAnalyst(investigationCase, actor);

        checkVersion(investigationCase, request.expectedVersion());

        if (request.text().length()
                > investigationProperties.maxNoteLength()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Note exceeds maximum allowed length of "
                            + investigationProperties.maxNoteLength()
            );
        }

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.recordNote(investigationCase);

        AnalystNote note = new AnalystNote(
                investigationCase,
                actor.id(),
                request.text()
        );

        entityManager.persist(note);

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.NOTE_ADDED,
                null,
                null,
                note.getId(),
                request.text().length(),
                investigationCase.getAssignedTo()
        );
    }

    // =========================================================
    // COMMON PERSISTENCE
    // =========================================================

    private CaseWorkflowResponse persistWorkflow(
            InvestigationCase investigationCase,
            CurrentUser actor,
            String fromStatus,
            AuditAction auditAction,
            String reason,
            String outcome,
            UUID noteId,
            Integer noteLength,
            UUID previousAssignedTo) {

        try {

            // Force the version update immediately.
            caseRepository.saveAndFlush(investigationCase);

        } catch (OptimisticLockingFailureException ex) {

            throw new ConcurrentCaseModificationException(
                    "Case was modified by another request. "
                            + "Refresh and try again."
            );
        }

        String toStatus = investigationCase.getStatus().name();

        Long newVersion = investigationCase.getVersion();

        String eventAction = auditAction.name();

        // -----------------------------------------------------
        // AUDIT EVENT
        // -----------------------------------------------------

        Map<String, Object> auditDetails = new LinkedHashMap<>();

        auditDetails.put("fromStatus", fromStatus);
        auditDetails.put("toStatus", toStatus);
        auditDetails.put("caseVersion", newVersion);

        if (reason != null) {
            auditDetails.put("reason", reason);
        }

        if (outcome != null) {
            auditDetails.put("outcome", outcome);
        }

        if (noteId != null) {
            auditDetails.put("noteId", noteId);
            auditDetails.put("noteLength", noteLength);
        }

        if (auditAction == AuditAction.CASE_CLAIMED
                || auditAction == AuditAction.CASE_RELEASED) {

            auditDetails.put("previousAssignedTo", previousAssignedTo);

            auditDetails.put(
                    "newAssignedTo",
                    investigationCase.getAssignedTo()
            );
        }

        AuditEvent auditEvent = new AuditEvent(
                investigationCase,
                actor.id(),
                ActorType.USER,
                auditAction,
                objectMapper.valueToTree(auditDetails),
                investigationCase.getAlert().getCorrelationId()
        );

        entityManager.persist(auditEvent);

        // -----------------------------------------------------
        // INVESTIGATION UPDATED EVENT
        // -----------------------------------------------------

        UUID eventId = UUID.randomUUID();

        InvestigationUpdatedPayload payload =
                new InvestigationUpdatedPayload(
                        investigationCase.getId(),
                        investigationCase.getAlert().getTransactionId(),
                        eventAction,
                        fromStatus,
                        toStatus,
                        actor.id(),
                        investigationCase.getAssignedTo(),
                        outcome,
                        noteId,
                        noteLength,
                        newVersion
                );

        InvestigationUpdatedEvent event =
                new InvestigationUpdatedEvent(
                        eventId,
                        "INVESTIGATION_UPDATED",
                        1,
                        "INVESTIGATION_CASE",
                        investigationCase.getId(),
                        investigationCase.getAlert().getCorrelationId(),
                        Instant.now(),
                        payload
                );

        // -----------------------------------------------------
        // OUTBOX EVENT
        // -----------------------------------------------------

        OutboxEvent outboxEvent = new OutboxEvent(
                eventId,
                "INVESTIGATION_CASE",
                investigationCase.getId(),
                investigationCase.getId().toString(),
                "INVESTIGATION_UPDATED",
                kafkaTopicProperties.investigationUpdated(),
                1,
                investigationCase.getAlert().getCorrelationId(),
                objectMapper.valueToTree(event)
        );

        outboxRepository.save(outboxEvent);

        return toResponse(investigationCase);
    }

    // =========================================================
    // COMMON VALIDATION
    // =========================================================

    private InvestigationCase loadCase(UUID caseId) {

        return caseRepository.findById(caseId)
                .orElseThrow(() ->
                        new CaseNotFoundException(
                                "Case not found: " + caseId
                        )
                );
    }

    private void checkVersion(
            InvestigationCase investigationCase,
            Long expectedVersion) {

        if (expectedVersion == null
                || !expectedVersion.equals(
                        investigationCase.getVersion())) {

            throw new ConcurrentCaseModificationException(
                    "Case was modified by another request. "
                            + "Refresh and try again."
            );
        }
    }

    private CurrentUser getCurrentUser(
            Authentication authentication) {

        return CurrentUser.from(authentication);
    }

    private void requireRole(CurrentUser actor, String role) {

        if (!actor.hasRole(role)) {

            throw new AccessDeniedException(
                    "You do not have permission to perform this action"
            );
        }
    }

    private void requireAssignedAnalyst(
            InvestigationCase investigationCase,
            CurrentUser actor) {

        requireRole(actor, "ANALYST");

        if (!actor.id().equals(investigationCase.getAssignedTo())) {

            throw new AccessDeniedException(
                    "Only the assigned analyst can perform this action"
            );
        }
    }

    private void requireAssignedAnalystOrAdmin(
            InvestigationCase investigationCase,
            CurrentUser actor) {

        boolean assignedAnalyst =
                actor.hasRole("ANALYST")
                        && actor.id().equals(
                                investigationCase.getAssignedTo()
                        );

        boolean admin = actor.hasRole("ADMIN");

        if (!assignedAnalyst && !admin) {

            throw new AccessDeniedException(
                    "Only the assigned analyst or an administrator "
                            + "can release this case"
            );
        }
    }

    // =========================================================
    // RESPONSE MAPPING
    // =========================================================

    private CaseWorkflowResponse toResponse(
            InvestigationCase investigationCase) {

        var alert = investigationCase.getAlert();

        AssignedAnalystResponse assignedAnalyst = null;

        if (investigationCase.getAssignedTo() != null) {

            assignedAnalyst = new AssignedAnalystResponse(
                    investigationCase.getAssignedTo(),
                    investigationCase.getAssignedToName()
            );
        }

        return new CaseWorkflowResponse(
                investigationCase.getId(),
                alert.getTransactionId(),
                alert.getId(),
                alert.getCustomerRef(),
                alert.getRiskScore(),
                alert.getRiskCategory(),
                investigationCase.getStatus(),
                investigationCase.getOutcome(),
                investigationCase.getAssignedTo(),
                assignedAnalyst,
                investigationCase.getVersion(),
                investigationCase.getCreatedAt(),
                investigationCase.getUpdatedAt(),
                investigationCase.getResolvedAt(),
                investigationCase.getClosedAt()
        );
    }
}
