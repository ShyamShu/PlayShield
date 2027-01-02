package com.payshield.investigation.DTO.Response;

import java.util.UUID;

public record IdentityUserSummaryResponse(
        UUID id,
        String displayName
) {
}