
package com.payshield.investigation.DTO.Response;

import java.time.Instant;
import java.util.UUID;

import com.payshield.investigation.Enums.CaseStatus;
import com.payshield.investigation.Enums.RiskCategory;

public record CaseResponse(

        UUID id,

        UUID alertId,

        UUID transactionId,

        String customerRef,

        Integer riskScore,

        RiskCategory riskCategory,

        CaseStatus status,

        UUID assignedTo,

        AssignedAnalystResponse assignedAnalyst,

        Long version,

        Instant createdAt,

        Instant updatedAt,

        Instant resolvedAt,

        Instant closedAt

) {
}
