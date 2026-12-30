package com.payshield.investigation.Entity;

import java.time.Instant;
import java.util.UUID;

import com.payshield.investigation.Enums.CaseOutcome;
import com.payshield.investigation.Enums.CaseStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "cases")
public class InvestigationCase {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alert_id", nullable = false, unique = true)
    private Alert alert;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CaseStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", length = 30)
    private CaseOutcome outcome;

    @Column(name = "assigned_to")
    private UUID assignedTo;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    protected InvestigationCase() {
    }

    public InvestigationCase(Alert alert) {
        this.alert = alert;
        this.status = CaseStatus.OPEN;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    // =========================================================
    // GETTERS
    // =========================================================
    public UUID getId() {
        return id;
    }

    public Alert getAlert() {
        return alert;
    }

    public CaseStatus getStatus() {
        return status;
    }

    public CaseOutcome getOutcome() {
        return outcome;
    }

    public UUID getAssignedTo() {
        return assignedTo;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    // =========================================================
    // PACKAGE-PRIVATE WORKFLOW MUTATIONS
    // Only CaseStateMachine in this package should call these.
    // =========================================================
    void claim(UUID analystId) {

        Instant now = Instant.now();

        this.status = CaseStatus.IN_REVIEW;
        this.assignedTo = analystId;
        this.updatedAt = now;
    }

    void release() {

        Instant now = Instant.now();

        this.status = CaseStatus.OPEN;
        this.assignedTo = null;
        this.updatedAt = now;
    }

    void escalate() {

        this.status = CaseStatus.ESCALATED;
        this.updatedAt = Instant.now();
    }

    void deEscalate() {

        this.status = CaseStatus.IN_REVIEW;
        this.updatedAt = Instant.now();
    }

    void resolve(CaseOutcome outcome) {

        Instant now = Instant.now();

        this.status = CaseStatus.RESOLVED;
        this.outcome = outcome;
        this.resolvedAt = now;
        this.closedAt = null;
        this.updatedAt = now;
    }

    void close() {

        Instant now = Instant.now();

        this.status = CaseStatus.CLOSED;
        this.closedAt = now;
        this.updatedAt = now;
    }

    void reopen() {

        Instant now = Instant.now();

        this.status = CaseStatus.IN_REVIEW;
        this.outcome = null;
        this.resolvedAt = null;
        this.closedAt = null;
        this.updatedAt = now;
    }

    void touch() {
        this.updatedAt = Instant.now();
    }
}
