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
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "cases")
public class InvestigationCase {

    @Id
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

    protected InvestigationCase() {}

    public InvestigationCase(Alert alert) {
        this.id = UUID.randomUUID();
        this.alert = alert;
        this.status = CaseStatus.OPEN;
        this.version = 0L;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() { return id; }
    public Alert getAlert() { return alert; }
    public CaseStatus getStatus() { return status; }
    public CaseOutcome getOutcome() { return outcome; }
    public UUID getAssignedTo() { return assignedTo; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public Instant getClosedAt() { return closedAt; }

    public void updateStatus(CaseStatus status, CaseOutcome outcome) {
        this.status = status;
        this.outcome = outcome;
        this.updatedAt = Instant.now();

        if (CaseStatus.RESOLVED.equals(status)) {
            this.resolvedAt = Instant.now();
        }

        if (CaseStatus.CLOSED.equals(status)) {
            this.closedAt = Instant.now();
        }
    }

    public void assignTo(UUID assignedTo) {
        this.assignedTo = assignedTo;
        this.updatedAt = Instant.now();
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public void setAlert(Alert alert) {
        this.alert = alert;
    }

    public void setStatus(CaseStatus status) {
        this.status = status;
    }

    public void setOutcome(CaseOutcome outcome) {
        this.outcome = outcome;
    }

    public void setAssignedTo(UUID assignedTo) {
        this.assignedTo = assignedTo;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public void setResolvedAt(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public void setClosedAt(Instant closedAt) {
        this.closedAt = closedAt;
    }
}