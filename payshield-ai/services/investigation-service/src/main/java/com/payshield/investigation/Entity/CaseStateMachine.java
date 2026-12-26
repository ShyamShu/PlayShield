package com.payshield.investigation.Entity;

import java.util.Objects;
import java.util.UUID;

import com.payshield.investigation.Enums.CaseOutcome;
import com.payshield.investigation.Enums.CaseStatus;
import com.payshield.investigation.Exceptions.casefile.InvalidCaseStateException;

public class CaseStateMachine {

    // =========================================================
    // CLAIM
    // OPEN -> IN_REVIEW
    // =========================================================
    public void claim(InvestigationCase investigationCase, UUID actorId) {

        Objects.requireNonNull(actorId, "Actor ID is required");

        requireStatus(investigationCase, CaseStatus.OPEN);

        if (investigationCase.getAssignedTo() != null) {
            throw new InvalidCaseStateException(
                    "Cannot claim an already assigned case"
            );
        }

        investigationCase.claim(actorId);
    }

    // =========================================================
    // RELEASE
    // IN_REVIEW -> OPEN
    // =========================================================
    public void release(InvestigationCase investigationCase) {

        requireStatus(investigationCase, CaseStatus.IN_REVIEW);

        investigationCase.release();
    }

    // =========================================================
    // ESCALATE
    // IN_REVIEW -> ESCALATED
    // =========================================================
    public void escalate(InvestigationCase investigationCase, UUID actorId) {

        requireStatus(investigationCase, CaseStatus.IN_REVIEW);

        requireAssignedActor(investigationCase, actorId);

        investigationCase.escalate();
    }

    // =========================================================
    // DE-ESCALATE
    // ESCALATED -> IN_REVIEW
    // =========================================================
    public void deEscalate(
            InvestigationCase investigationCase,
            UUID actorId
    ) {

        requireStatus(investigationCase, CaseStatus.ESCALATED);

        requireAssignedActor(investigationCase, actorId);

        investigationCase.deEscalate();
    }

    // =========================================================
    // RESOLVE
    // IN_REVIEW / ESCALATED -> RESOLVED
    // =========================================================
    public void resolve(
            InvestigationCase investigationCase,
            UUID actorId,
            CaseOutcome outcome
    ) {

        if (outcome == null) {
            throw new InvalidCaseStateException(
                    "Resolution outcome is required"
            );
        }

        CaseStatus currentStatus = investigationCase.getStatus();

        if (currentStatus != CaseStatus.IN_REVIEW
                && currentStatus != CaseStatus.ESCALATED) {

            throw new InvalidCaseStateException(
                    "Only IN_REVIEW or ESCALATED cases can be resolved"
            );
        }

        requireAssignedActor(investigationCase, actorId);

        investigationCase.resolve(outcome);
    }

    // =========================================================
    // CLOSE
    // RESOLVED -> CLOSED
    // =========================================================
    public void close(InvestigationCase investigationCase, UUID actorId) {

        requireStatus(investigationCase, CaseStatus.RESOLVED);

        requireAssignedActor(investigationCase, actorId);

        investigationCase.close();
    }

    // =========================================================
    // REOPEN
    // RESOLVED -> IN_REVIEW
    // =========================================================
    public void reopen(InvestigationCase investigationCase, UUID actorId) {

        requireStatus(investigationCase, CaseStatus.RESOLVED);

        requireAssignedActor(investigationCase, actorId);

        investigationCase.reopen();
    }

    public void recordNote(InvestigationCase investigationCase) {

        CaseStatus status = investigationCase.getStatus();

        if (status != CaseStatus.IN_REVIEW
                && status != CaseStatus.ESCALATED
                && status != CaseStatus.RESOLVED) {

            throw new InvalidCaseStateException(
                    "Notes cannot be added in the current case status"
            );
        }

        investigationCase.touch();
    }

    // =========================================================
    // COMMON VALIDATION
    // =========================================================
    private void requireStatus(
            InvestigationCase investigationCase,
            CaseStatus expectedStatus
    ) {

        if (investigationCase.getStatus() != expectedStatus) {

            throw new InvalidCaseStateException(
                    "Action is not allowed when case status is "
                    + investigationCase.getStatus()
            );
        }
    }

    private void requireAssignedActor(
            InvestigationCase investigationCase,
            UUID actorId
    ) {

        if (actorId == null) {
            throw new InvalidCaseStateException(
                    "Actor ID is required"
            );
        }

        if (!actorId.equals(investigationCase.getAssignedTo())) {
            throw new InvalidCaseStateException(
                    "Only the assigned analyst can perform this action"
            );
        }
    }
}
