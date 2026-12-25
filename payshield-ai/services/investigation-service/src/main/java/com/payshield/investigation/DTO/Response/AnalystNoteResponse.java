package com.payshield.investigation.DTO.Response;


import java.time.Instant;
import java.util.UUID;

public record AnalystNoteResponse(

        UUID id,

        UUID caseId,

        UUID authorId,

        String body,

        Instant createdAt

) {
}
