
package com.payshield.investigation.DTO.Request;

import java.util.UUID;

public record InvestigationUpdatedPayload(

        UUID caseId,

        UUID transactionId,

        String action,

        String fromStatus,

        String toStatus,

        UUID actorId,

        UUID assignedTo,

        String outcome,

        String reason,

        UUID noteId,

        Integer noteLength,

        Long caseVersion

) {}
