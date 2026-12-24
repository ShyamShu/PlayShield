package com.payshield.investigation.Config;



import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import com.payshield.investigation.Enums.RiskCategory;

import jakarta.validation.constraints.NotNull;

@Validated
@ConfigurationProperties(prefix = "payshield.investigation")
public record InvestigationProperties(
        @NotNull RiskCategory alertThreshold
) {}
