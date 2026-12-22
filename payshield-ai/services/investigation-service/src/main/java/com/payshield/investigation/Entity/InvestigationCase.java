package com.payshield.investigation.Entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "outcome", length = 30)
    private String outcome;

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
        this.status = "OPEN";
        this.version = 0L;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() { return id; }
    public Alert getAlert() { return alert; }
    public String getStatus() { return status; }
    public String getOutcome() { return outcome; }
    public UUID getAssignedTo() { return assignedTo; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public Instant getClosedAt() { return closedAt; }

    public void updateStatus(String status, String outcome) {
        this.status = status;
        this.outcome = outcome;
        this.updatedAt = Instant.now();

        if ("RESOLVED".equals(status)) {
            this.resolvedAt = Instant.now();
        }

        if ("CLOSED".equals(status)) {
            this.closedAt = Instant.now();
        }
    }

    public void assignTo(UUID assignedTo) {
        this.assignedTo = assignedTo;
        this.updatedAt = Instant.now();
    }
}