
package com.payshield.investigation.DTO.Request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record AddNoteRequest(

        @NotNull
        @PositiveOrZero
        Long expectedVersion,

        @NotBlank
        String text

) {}
