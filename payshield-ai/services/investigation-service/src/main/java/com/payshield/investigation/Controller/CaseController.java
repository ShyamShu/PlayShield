package com.payshield.investigation.Controller;

import java.time.Instant;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.payshield.investigation.DTO.Response.AnalystNoteResponse;
import com.payshield.investigation.DTO.Response.AuditEventResponse;
import com.payshield.investigation.DTO.Response.CaseDetailResponse;
import com.payshield.investigation.DTO.Response.CaseResponse;
import com.payshield.investigation.DTO.Response.InvestigationDashboardResponse;
import com.payshield.investigation.DTO.Response.PageResponse;
import com.payshield.investigation.Enums.CaseStatus;
import com.payshield.investigation.Enums.RiskCategory;
import com.payshield.investigation.Services.CaseService;

@RestController
@RequestMapping("/api/v1/cases")
@PreAuthorize("hasAnyRole('ADMIN', 'ANALYST', 'AUDITOR')")
public class CaseController {

    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    @GetMapping
    public PageResponse<CaseResponse> getCases(
            @RequestParam(required = false) CaseStatus status,
            @RequestParam(required = false) RiskCategory category,
            @RequestParam(required = false) String customerRef,
            @RequestParam(required = false) UUID assignedTo,
            @RequestParam(defaultValue = "false") boolean mine,
            @RequestParam(defaultValue = "false") boolean unassigned,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String direction,
            Authentication authentication
    ) {

        return caseService.getCases(
                status,
                category,
                customerRef,
                assignedTo,
                mine,
                unassigned,
                from,
                to,
                page,
                size,
                sortBy,
                direction,
                authentication
        );
    }

    @GetMapping("/{id}")
    public CaseDetailResponse getCaseById(
            @PathVariable UUID id) {

        return caseService.getCaseById(id);
    }

    @GetMapping("/{id}/notes")
    public PageResponse<AnalystNoteResponse> getCaseNotes(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return caseService.getCaseNotes(id, page, size);
    }

    @GetMapping("/{id}/audit")
    public PageResponse<AuditEventResponse> getCaseAudit(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {

        return caseService.getCaseAudit(
                id,
                page,
                size,
                authentication
        );
    }

    @GetMapping("/dashboard")
    public InvestigationDashboardResponse getDashboard(
            Authentication authentication) {

        return caseService.getDashboard(authentication);
    }
}
