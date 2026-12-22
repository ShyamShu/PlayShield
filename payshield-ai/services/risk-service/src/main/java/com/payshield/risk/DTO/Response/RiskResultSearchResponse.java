package com.payshield.risk.DTO.Response;



import java.util.List;

public record RiskResultSearchResponse(
        List<RiskResultSummaryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {}

