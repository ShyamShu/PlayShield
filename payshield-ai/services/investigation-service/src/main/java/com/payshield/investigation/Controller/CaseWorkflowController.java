
package com.payshield.investigation.Controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.payshield.investigation.DTO.Request.AddNoteRequest;
import com.payshield.investigation.DTO.Request.CaseActionRequest;
import com.payshield.investigation.DTO.Request.ClaimCaseRequest;
import com.payshield.investigation.DTO.Request.CloseCaseRequest;
import com.payshield.investigation.DTO.Request.ResolveCaseRequest;
import com.payshield.investigation.DTO.Response.CaseWorkflowResponse;
import com.payshield.investigation.Services.CaseWorkflowService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/cases/{id}")
@Validated
@PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
public class CaseWorkflowController {

    private final CaseWorkflowService workflowService;

    public CaseWorkflowController(
            CaseWorkflowService workflowService
    ) {
        this.workflowService = workflowService;
    }

    // =========================================================
    // CLAIM
    // =========================================================

    @PostMapping("/claim")
    public ResponseEntity<CaseWorkflowResponse> claim(
            @PathVariable UUID id,
            @Valid @RequestBody ClaimCaseRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                workflowService.claim(id, request, authentication)
        );
    }

    // =========================================================
    // RELEASE
    // =========================================================

    @PostMapping("/release")
    public ResponseEntity<CaseWorkflowResponse> release(
            @PathVariable UUID id,
            @Valid @RequestBody CaseActionRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                workflowService.release(id, request, authentication)
        );
    }

    // =========================================================
    // ESCALATE
    // =========================================================

    @PostMapping("/escalate")
    public ResponseEntity<CaseWorkflowResponse> escalate(
            @PathVariable UUID id,
            @Valid @RequestBody CaseActionRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                workflowService.escalate(id, request, authentication)
        );
    }

    // =========================================================
    // DE-ESCALATE
    // =========================================================

    @PostMapping("/de-escalate")
    public ResponseEntity<CaseWorkflowResponse> deEscalate(
            @PathVariable UUID id,
            @Valid @RequestBody CaseActionRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                workflowService.deEscalate(id, request, authentication)
        );
    }

    // =========================================================
    // RESOLVE
    // =========================================================

    @PostMapping("/resolve")
    public ResponseEntity<CaseWorkflowResponse> resolve(
            @PathVariable UUID id,
            @Valid @RequestBody ResolveCaseRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                workflowService.resolve(id, request, authentication)
        );
    }

    // =========================================================
    // CLOSE
    // =========================================================

    @PostMapping("/close")
    public ResponseEntity<CaseWorkflowResponse> close(
            @PathVariable UUID id,
            @Valid @RequestBody CloseCaseRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                workflowService.close(id, request, authentication)
        );
    }

    // =========================================================
    // REOPEN
    // =========================================================

    @PostMapping("/reopen")
    public ResponseEntity<CaseWorkflowResponse> reopen(
            @PathVariable UUID id,
            @Valid @RequestBody CaseActionRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                workflowService.reopen(id, request, authentication)
        );
    }

    // =========================================================
    // ADD NOTE
    // =========================================================

    @PostMapping("/notes")
    public ResponseEntity<CaseWorkflowResponse> addNote(
            @PathVariable UUID id,
            @Valid @RequestBody AddNoteRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                workflowService.addNote(id, request, authentication)
        );
    }
}
