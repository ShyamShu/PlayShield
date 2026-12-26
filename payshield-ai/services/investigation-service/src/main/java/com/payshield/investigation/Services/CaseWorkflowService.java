package com.payshield.investigation.Services;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.payshield.investigation.Config.InvestigationProperties;
import com.payshield.investigation.Config.KafkaTopicProperties;
import com.payshield.investigation.DTO.Request.AddNoteRequest;
import com.payshield.investigation.DTO.Request.CaseActionRequest;
import com.payshield.investigation.DTO.Request.ClaimCaseRequest;
import com.payshield.investigation.DTO.Request.CloseCaseRequest;
import com.payshield.investigation.DTO.Request.InvestigationUpdatedEvent;
import com.payshield.investigation.DTO.Request.InvestigationUpdatedPayload;
import com.payshield.investigation.DTO.Request.ResolveCaseRequest;
import com.payshield.investigation.DTO.Response.CaseWorkflowResponse;
import com.payshield.investigation.Entity.AnalystNote;
import com.payshield.investigation.Entity.AuditEvent;
import com.payshield.investigation.Entity.CaseStateMachine;
import com.payshield.investigation.Entity.InvestigationCase;
import com.payshield.investigation.Entity.OutboxEvent;
import com.payshield.investigation.Enums.ActorType;
import com.payshield.investigation.Enums.AuditAction;
import com.payshield.investigation.Exceptions.casefile.CaseNotFoundException;
import com.payshield.investigation.Exceptions.casefile.ConcurrentCaseModificationException;
import com.payshield.investigation.Repository.AnalystNoteRepository;
import com.payshield.investigation.Repository.AuditEventRepository;
import com.payshield.investigation.Repository.InvestigationCaseRepository;
import com.payshield.investigation.Repository.OutboxEventRepository;
import com.payshield.investigation.Security.CurrentUser;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import tools.jackson.databind.ObjectMapper;

@Service
public class CaseWorkflowService {

    private final InvestigationCaseRepository caseRepository;
    private final AnalystNoteRepository noteRepository;
    private final AuditEventRepository auditRepository;
    private final OutboxEventRepository outboxRepository;

    @PersistenceContext
    private EntityManager entityManager;

    private final InvestigationProperties investigationProperties;
    private final KafkaTopicProperties kafkaTopicProperties;
    private final ObjectMapper objectMapper;

    private final CaseStateMachine stateMachine
            = new CaseStateMachine();

    public CaseWorkflowService(
            InvestigationCaseRepository caseRepository,
            AnalystNoteRepository noteRepository,
            AuditEventRepository auditRepository,
            OutboxEventRepository outboxRepository,
            InvestigationProperties investigationProperties,
            KafkaTopicProperties kafkaTopicProperties,
            ObjectMapper objectMapper
    ) {
        this.caseRepository = caseRepository;
        this.noteRepository = noteRepository;
        this.auditRepository = auditRepository;
        this.outboxRepository = outboxRepository;
        this.investigationProperties = investigationProperties;
        this.kafkaTopicProperties = kafkaTopicProperties;
        this.objectMapper = objectMapper;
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
            Authentication authentication
    ) {

        CurrentUser actor = getCurrentUser(authentication);

        requireRole(actor, "ANALYST");

        InvestigationCase investigationCase = loadCase(caseId);

        checkVersion(investigationCase, request.expectedVersion());

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.claim(investigationCase, actor.id());

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_CLAIMED,
                "CASE_CLAIMED",
                null,
                null,
                null,
                null,
                null
        );
    }

    // =========================================================
    // RELEASE
    // IN_REVIEW -> OPEN
    // Assigned analyst OR ADMIN
    // =========================================================
    @Transactional
    public CaseWorkflowResponse release(
            UUID caseId,
            CaseActionRequest request,
            Authentication authentication
    ) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        checkVersion(investigationCase, request.expectedVersion());

        requireAssignedAnalystOrAdmin(investigationCase, actor);

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.release(investigationCase);

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_RELEASED,
                "CASE_RELEASED",
                request.reason(),
                null,
                null,
                null,
                null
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
            Authentication authentication
    ) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        checkVersion(investigationCase, request.expectedVersion());

        requireAssignedAnalyst(investigationCase, actor);

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.escalate(investigationCase, actor.id());

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_ESCALATED,
                "CASE_ESCALATED",
                request.reason(),
                null,
                null,
                null,
                null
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
            Authentication authentication
    ) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        checkVersion(investigationCase, request.expectedVersion());

        requireAssignedAnalyst(investigationCase, actor);

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.deEscalate(investigationCase, actor.id());

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_DE_ESCALATED,
                "CASE_DE_ESCALATED",
                request.reason(),
                null,
                null,
                null,
                null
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
            Authentication authentication
    ) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        checkVersion(investigationCase, request.expectedVersion());

        requireAssignedAnalyst(investigationCase, actor);

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.resolve(
                investigationCase,
                actor.id(),
                request.outcome()
        );

        // Resolution rationale is stored as a note.
        // It does NOT generate a second NOTE_ADDED audit event.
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
                "CASE_RESOLVED",
                request.rationale(),
                request.outcome().name(),
                rationaleNote.getId(),
                request.rationale().length(),
                null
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
            Authentication authentication
    ) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        checkVersion(investigationCase, request.expectedVersion());

        requireAssignedAnalyst(investigationCase, actor);

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.close(investigationCase, actor.id());

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_CLOSED,
                "CASE_CLOSED",
                null,
                null,
                null,
                null,
                null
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
            Authentication authentication
    ) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        checkVersion(investigationCase, request.expectedVersion());

        requireAssignedAnalyst(investigationCase, actor);

        String fromStatus = investigationCase.getStatus().name();

        stateMachine.reopen(investigationCase, actor.id());

        return persistWorkflow(
                investigationCase,
                actor,
                fromStatus,
                AuditAction.CASE_REOPENED,
                "CASE_REOPENED",
                request.reason(),
                null,
                null,
                null,
                null
        );
    }

    // =========================================================
    // ADD NOTE
    // Allowed: IN_REVIEW, ESCALATED, RESOLVED
    // Assigned analyst only
    // =========================================================
    @Transactional
    public CaseWorkflowResponse addNote(
            UUID caseId,
            AddNoteRequest request,
            Authentication authentication
    ) {

        CurrentUser actor = getCurrentUser(authentication);

        InvestigationCase investigationCase = loadCase(caseId);

        checkVersion(investigationCase, request.expectedVersion());

        requireAssignedAnalyst(investigationCase, actor);

        if (request.text().length()
                > investigationProperties.maxNoteLength()) {

            throw new IllegalArgumentException(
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
                "NOTE_ADDED",
                null,
                null,
                note.getId(),
                request.text().length(),
                null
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
            String eventAction,
            String reason,
            String outcome,
            UUID noteId,
            Integer noteLength,
            Void unused
    ) {

        try {

            // Flush forces the @Version update now.
            // An optimistic locking exception is caught here.
            caseRepository.saveAndFlush(investigationCase);

        } catch (OptimisticLockingFailureException ex) {

            throw new ConcurrentCaseModificationException(
                    "Case was modified by another request. "
                    + "Refresh and try again."
            );
        }

        String toStatus = investigationCase.getStatus().name();

        Long newVersion = investigationCase.getVersion();

        UUID auditId = UUID.randomUUID();

        Map<String, Object> auditDetails = new LinkedHashMap<>();

        auditDetails.put("fromStatus", fromStatus);
        auditDetails.put("toStatus", toStatus);
        auditDetails.put("reason", reason);
        auditDetails.put("outcome", outcome);
        auditDetails.put("caseVersion", newVersion);
        auditDetails.put("noteId", noteId);
        auditDetails.put("noteLength", noteLength);

        AuditEvent auditEvent = new AuditEvent(
                investigationCase,
                actor.id(),
                ActorType.USER,
                auditAction,
                objectMapper.valueToTree(auditDetails),
                investigationCase.getAlert().getCorrelationId()
        );

        entityManager.persist(auditEvent);
        UUID eventId = UUID.randomUUID();

        InvestigationUpdatedPayload payload
                = new InvestigationUpdatedPayload(
                        investigationCase.getId(),
                        investigationCase.getAlert().getTransactionId(),
                        eventAction,
                        fromStatus,
                        toStatus,
                        actor.id(),
                        investigationCase.getAssignedTo(),
                        outcome,
                        reason,
                        noteId,
                        noteLength,
                        newVersion
                );

        InvestigationUpdatedEvent event
                = new InvestigationUpdatedEvent(
                        eventId,
                        "INVESTIGATION_UPDATED",
                        1,
                        "INVESTIGATION_CASE",
                        investigationCase.getId(),
                        investigationCase.getAlert().getCorrelationId(),
                        Instant.now(),
                        payload
                );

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
                .orElseThrow(()
                        -> new CaseNotFoundException(
                                "Case not found: " + caseId
                        )
                );
    }

    private void checkVersion(
            InvestigationCase investigationCase,
            Long expectedVersion
    ) {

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
            Authentication authentication
    ) {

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
            CurrentUser actor
    ) {

        requireRole(actor, "ANALYST");

        if (!actor.id().equals(investigationCase.getAssignedTo())) {

            throw new AccessDeniedException(
                    "Only the assigned analyst can perform this action"
            );
        }
    }

    private void requireAssignedAnalystOrAdmin(
            InvestigationCase investigationCase,
            CurrentUser actor
    ) {

        boolean assignedAnalyst
                = actor.hasRole("ANALYST")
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
            InvestigationCase investigationCase
    ) {

        var alert = investigationCase.getAlert();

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
                investigationCase.getVersion(),
                investigationCase.getCreatedAt(),
                investigationCase.getUpdatedAt(),
                investigationCase.getResolvedAt(),
                investigationCase.getClosedAt()
        );
    }
}
