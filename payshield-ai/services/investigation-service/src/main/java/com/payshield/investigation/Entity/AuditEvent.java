package com.payshield.investigation.Entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.payshield.investigation.Enums.ActorType;
import com.payshield.investigation.Enums.AuditAction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "audit_events")
public class AuditEvent {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private InvestigationCase investigationCase;

    @Column(name = "actor_id")
    private UUID actorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "actor_type", nullable = false, length = 10)
    private ActorType actorType;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 50)
    private AuditAction action;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details", nullable = false, columnDefinition = "jsonb")
    private JsonNode details;

    @Column(name = "correlation_id", length = 64)
    private String correlationId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected AuditEvent() {}

    public AuditEvent(
            InvestigationCase investigationCase,
            UUID actorId,
            ActorType actorType,
            AuditAction action,
            JsonNode details,
            String correlationId) {

        this.id = UUID.randomUUID();
        this.investigationCase = investigationCase;
        this.actorId = actorId;
        this.actorType = actorType;
        this.action = action;
        this.details = details;
        this.correlationId = correlationId;
        this.occurredAt = Instant.now();
    }

    public UUID getId() { return id; }
    public InvestigationCase getInvestigationCase() { return investigationCase; }
    public UUID getActorId() { return actorId; }
    public ActorType getActorType() { return actorType; }
    public AuditAction getAction() { return action; }
    public JsonNode getDetails() { return details; }
    public String getCorrelationId() { return correlationId; }
    public Instant getOccurredAt() { return occurredAt; }

    public void setId(UUID id) {
        this.id = id;
    }

    public void setInvestigationCase(InvestigationCase investigationCase) {
        this.investigationCase = investigationCase;
    }

    public void setActorId(UUID actorId) {
        this.actorId = actorId;
    }

    public void setActorType(ActorType actorType) {
        this.actorType = actorType;
    }

    public void setAction(AuditAction action) {
        this.action = action;
    }

    public void setDetails(JsonNode details) {
        this.details = details;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public void setOccurredAt(Instant occurredAt) {
        this.occurredAt = occurredAt;
    }
}