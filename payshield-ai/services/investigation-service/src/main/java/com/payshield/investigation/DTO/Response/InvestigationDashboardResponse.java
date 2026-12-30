package com.payshield.investigation.DTO.Response;


import java.util.List;

public record InvestigationDashboardResponse(

        List<StatusCountResponse> casesByStatus,

        List<CategoryCountResponse> activeCasesByCategory,

        long unassignedOpenCases,

        long myActiveCases

) {
}