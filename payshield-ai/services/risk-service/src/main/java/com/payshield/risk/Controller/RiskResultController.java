package com.payshield.risk.Controller;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.payshield.risk.DTO.Response.RiskDashboardResponse;
import com.payshield.risk.DTO.Response.RiskResultResponse;
import com.payshield.risk.DTO.Response.RiskResultSearchResponse;
import com.payshield.risk.Enums.RiskCategory;
import com.payshield.risk.Services.RiskResultService;

@RestController
@RequestMapping("/api/v1/risk-results")
public class RiskResultController {

    private final RiskResultService riskResultService;

    public RiskResultController(RiskResultService riskResultService) {
        this.riskResultService = riskResultService;
    }

    @GetMapping("/{transactionId}")
    public ResponseEntity<RiskResultResponse> getRiskResult(
            @PathVariable UUID transactionId) {

        RiskResultResponse response
                = riskResultService.getRiskResult(transactionId);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<RiskResultSearchResponse> searchRiskResults(
            @RequestParam(required = false) RiskCategory category,
            @RequestParam(required = false) String customerRef,
            @RequestParam(required = false) Integer minScore,
            @RequestParam(required = false) Integer maxScore,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "evaluatedAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction
    ) {

        RiskResultSearchResponse response
                = riskResultService.searchRiskResults(
                        category,
                        customerRef,
                        minScore,
                        maxScore,
                        from,
                        to,
                        page,
                        size,
                        sortBy,
                        direction
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/dashboard")
    public ResponseEntity<RiskDashboardResponse> getDashboardStats(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to
    ) {

        RiskDashboardResponse response
                = riskResultService.getDashboardStats(from, to);

        return ResponseEntity.ok(response);
    }

}
