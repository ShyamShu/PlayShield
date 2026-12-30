
package com.payshield.investigation.DTO.Request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record AddNoteRequest(

        @NotNull(message = "Expected version is required")
        @PositiveOrZero(message = "Expected version cannot be negative")
        Long expectedVersion,

        @NotBlank(message = "Note text cannot be blank")
        @Size(max = 2000, message = "Note cannot exceed 2000 characters")
        String text

) {
}
