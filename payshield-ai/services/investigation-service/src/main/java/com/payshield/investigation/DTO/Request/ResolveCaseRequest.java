
package com.payshield.investigation.DTO.Request;

import com.payshield.investigation.Enums.CaseOutcome;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ResolveCaseRequest(

        @NotNull
        @PositiveOrZero
        Long expectedVersion,

        @NotNull
        CaseOutcome outcome,

        @NotBlank
        @Size(max = 500)
        String rationale

) {}
