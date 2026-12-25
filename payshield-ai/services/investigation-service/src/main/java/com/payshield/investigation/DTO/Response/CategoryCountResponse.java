package com.payshield.investigation.DTO.Response;


import com.payshield.investigation.Enums.RiskCategory;

public record CategoryCountResponse(
        RiskCategory category,
        long count
) {
}
