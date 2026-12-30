
package com.payshield.investigation.Config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import com.payshield.investigation.Enums.RiskCategory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Validated
@ConfigurationProperties(prefix = "payshield.investigation")
public record InvestigationProperties(

        @NotNull
        RiskCategory alertThreshold,

        @Min(1)
        @Max(500)
        int maxPageSize,

        @Min(1)
        @Max(10000)
        int maxNoteLength,

        @NotNull
        @Valid
        Outbox outbox

) {

    public record Outbox(

            @NotNull
            Duration pollInterval,

            @Min(1)
            @Max(1000)
            int batchSize

    ) {}
}
