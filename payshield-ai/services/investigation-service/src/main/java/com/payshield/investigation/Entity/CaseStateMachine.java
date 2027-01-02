
package com.payshield.investigation.Entity;

import java.util.Objects;
import java.util.UUID;

import com.payshield.investigation.Enums.CaseOutcome;
import com.payshield.investigation.Enums.CaseStatus;
import com.payshield.investigation.Exceptions.casefile.InvalidCaseStateException;

public class CaseStateMachine {

    public void claim(
            InvestigationCase investigationCase,
            UUID analystId,
            String analystName) {

        Objects.requireNonNull(investigationCase, "Case cannot be null");
        Objects.requireNonNull(analystId, "Analyst ID cannot be null");

        if (analystName == null || analystName.isBlank()) {
            throw new IllegalArgumentException(
                    "Analyst name cannot be empty"
            );
        }

        requireStatus(investigationCase, "OPEN");

        if (investigationCase.getAssignedTo() != null) {
            throw new InvalidCaseStateException(
                    "Case is already assigned"
            );
        }

        investigationCase.claim(analystId, analystName);
    }

    public void release(InvestigationCase investigationCase) {

        Objects.requireNonNull(investigationCase, "Case cannot be null");

        if (investigationCase.getStatus() != CaseStatus.IN_REVIEW
                && investigationCase.getStatus() != CaseStatus.ESCALATED) {

            throw new InvalidCaseStateException(
                    "Only IN_REVIEW or ESCALATED cases can be released"
            );
        }

        investigationCase.release();
    }

    public void escalate(InvestigationCase investigationCase) {

        Objects.requireNonNull(investigationCase, "Case cannot be null");

        requireStatus(investigationCase, "IN_REVIEW");

        investigationCase.escalate();
    }

    public void deEscalate(InvestigationCase investigationCase) {

        Objects.requireNonNull(investigationCase, "Case cannot be null");

        requireStatus(investigationCase, "ESCALATED");

        investigationCase.deEscalate();
    }

    public void resolve(
            InvestigationCase investigationCase,
            CaseOutcome outcome) {

        Objects.requireNonNull(investigationCase, "Case cannot be null");
        Objects.requireNonNull(outcome, "Outcome cannot be null");

        if (investigationCase.getStatus() != CaseStatus.IN_REVIEW
                && investigationCase.getStatus() != CaseStatus.ESCALATED) {

            throw new InvalidCaseStateException(
                    "Only IN_REVIEW or ESCALATED cases can be resolved"
            );
        }

        investigationCase.resolve(outcome);
    }

    public void close(InvestigationCase investigationCase) {

        Objects.requireNonNull(investigationCase, "Case cannot be null");

        requireStatus(investigationCase, "RESOLVED");

        investigationCase.close();
    }

    public void reopen(InvestigationCase investigationCase) {

        Objects.requireNonNull(investigationCase, "Case cannot be null");

        requireStatus(investigationCase, "RESOLVED");

        investigationCase.reopen();
    }

    public void recordNote(InvestigationCase investigationCase) {

        Objects.requireNonNull(investigationCase, "Case cannot be null");

        CaseStatus status = investigationCase.getStatus();

        if (status != CaseStatus.IN_REVIEW
                && status != CaseStatus.ESCALATED
                && status != CaseStatus.RESOLVED) {

            throw new InvalidCaseStateException(
                    "Notes can only be added to IN_REVIEW, ESCALATED or RESOLVED cases"
            );
        }

        investigationCase.touch();
    }

    private void requireStatus(
            InvestigationCase investigationCase,
            String expectedStatus) {

        if (!investigationCase.getStatus().name().equals(expectedStatus)) {
            throw new InvalidCaseStateException(
                    "Invalid case transition. Current status: "
                            + investigationCase.getStatus()
                            + ", expected status: " + expectedStatus
            );
        }
    }
}
