
package com.payshield.investigation.DTO.Response;

import java.time.Instant;
import java.util.UUID;

import com.payshield.investigation.Enums.CaseOutcome;
import com.payshield.investigation.Enums.CaseStatus;

public record CaseDetailResponse(

        UUID id,

        CaseStatus status,

        CaseOutcome outcome,

        UUID assignedTo,

        AssignedAnalystResponse assignedAnalyst,

        Long version,

        Instant createdAt,

        Instant updatedAt,

        Instant resolvedAt,

        Instant closedAt,

        AlertEvidenceResponse alert

) {
}
