
package com.payshield.investigation.DTO.Request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ClaimCaseRequest(

        @NotNull
        @PositiveOrZero
        Long expectedVersion

) {}
