package com.payshield.investigation.Controller;

import java.time.Instant;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.payshield.investigation.DTO.Response.AlertDetailResponse;
import com.payshield.investigation.DTO.Response.AlertResponse;
import com.payshield.investigation.DTO.Response.PageResponse;
import com.payshield.investigation.Enums.RiskCategory;
import com.payshield.investigation.Services.AlertService;

@RestController
@RequestMapping("/api/v1/alerts")
@PreAuthorize("hasAnyRole('ADMIN', 'ANALYST', 'AUDITOR')")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public PageResponse<AlertResponse> getAlerts(

            @RequestParam(required = false)
            RiskCategory category,

            @RequestParam(required = false)
            String customerRef,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant from,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant to,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size,

            @RequestParam(defaultValue = "evaluatedAt")
            String sortBy,

            @RequestParam(defaultValue = "DESC")
            String direction

    ) {

        return alertService.getAlerts(
                category,
                customerRef,
                from,
                to,
                page,
                size,
                sortBy,
                direction
        );
    }

    @GetMapping("/{id}")
    public AlertDetailResponse getAlertById(
            @PathVariable UUID id) {

        return alertService.getAlertById(id);
    }
}