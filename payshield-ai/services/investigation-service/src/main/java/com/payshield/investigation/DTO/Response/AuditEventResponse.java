package com.payshield.investigation.DTO.Response;


import java.time.Instant;
import java.util.UUID;

import com.payshield.investigation.Enums.ActorType;
import com.payshield.investigation.Enums.AuditAction;

import tools.jackson.databind.JsonNode;

public record AuditEventResponse(

        UUID id,

        UUID caseId,

        UUID actorId,

        ActorType actorType,

        AuditAction action,

        JsonNode details,

        String correlationId,

        Instant occurredAt

) {
}
