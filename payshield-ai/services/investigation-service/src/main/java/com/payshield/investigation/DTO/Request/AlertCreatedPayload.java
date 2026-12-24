package com.payshield.investigation.DTO.Request;



import java.util.List;
import java.util.UUID;

public record AlertCreatedPayload(
        UUID alertId,
        UUID caseId,
        UUID transactionId,
        String customerRef,
        Integer riskScore,
        String riskCategory,
        Integer rulesetVersion,
        List<String> triggeredRuleCodes,
        String caseStatus
) {}

