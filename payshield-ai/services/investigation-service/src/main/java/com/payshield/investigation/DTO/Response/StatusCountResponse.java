package com.payshield.investigation.DTO.Response;


import com.payshield.investigation.Enums.CaseStatus;

public record StatusCountResponse(
        CaseStatus status,
        long count
) {
}
