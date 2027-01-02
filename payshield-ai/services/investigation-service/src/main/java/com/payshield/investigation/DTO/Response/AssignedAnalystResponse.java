
package com.payshield.investigation.DTO.Response;

import java.util.UUID;

public record AssignedAnalystResponse(
        UUID id,
        String displayName
) {
}
