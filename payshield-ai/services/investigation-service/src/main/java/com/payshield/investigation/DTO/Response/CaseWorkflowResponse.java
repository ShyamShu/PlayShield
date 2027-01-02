package com.payshield.investigation.DTO.Response;

import java.time.Instant;
import java.util.UUID;

import com.payshield.investigation.Enums.CaseOutcome;
import com.payshield.investigation.Enums.CaseStatus;
import com.payshield.investigation.Enums.RiskCategory;

public record CaseWorkflowResponse(
        UUID id,
        UUID transactionId,
        UUID alertId,
        String customerRef,
        Integer riskScore,
        RiskCategory riskCategory,
        CaseStatus status,
        CaseOutcome outcome,
        UUID assignedTo,
        AssignedAnalystResponse assignedAnalyst,
        Long version,
        Instant createdAt,
        Instant updatedAt,
        Instant resolvedAt,
        Instant closedAt
) {
}