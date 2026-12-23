package com.payshield.investigation.Entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "case_assignments")
public class CaseAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private InvestigationCase investigationCase;

    @Column(name = "assignee_id", nullable = false)
    private UUID assigneeId;

    @Column(name = "assigned_by", nullable = false)
    private UUID assignedBy;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    protected CaseAssignment() {}

    public CaseAssignment(
            InvestigationCase investigationCase,
            UUID assigneeId,
            UUID assignedBy,
            String reason) {

        this.investigationCase = investigationCase;
        this.assigneeId = assigneeId;
        this.assignedBy = assignedBy;
        this.reason = reason;
        this.assignedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public InvestigationCase getInvestigationCase() { return investigationCase; }
    public UUID getAssigneeId() { return assigneeId; }
    public UUID getAssignedBy() { return assignedBy; }
    public String getReason() { return reason; }
    public Instant getAssignedAt() { return assignedAt; }
}