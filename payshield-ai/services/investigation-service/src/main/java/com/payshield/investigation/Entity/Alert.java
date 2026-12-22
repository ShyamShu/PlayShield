package com.payshield.investigation.Entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.payshield.investigation.Enums.RiskCategory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "alerts")
public class Alert {


    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "transaction_id", nullable = false, unique = true)
    private UUID transactionId;

    @Column(name = "risk_result_id", nullable = false)
    private UUID riskResultId;

    @Column(name = "source_event_id", nullable = false, unique = true)
    private UUID sourceEventId;

    @Column(name = "customer_ref", nullable = false, length = 64)
    private String customerRef;

    @Column(name = "risk_score", nullable = false)
    private Integer riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_category", nullable = false, length = 10)
    private RiskCategory riskCategory;

    @Column(name = "ruleset_version", nullable = false)
    private Integer rulesetVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "transaction_snapshot", nullable = false, columnDefinition = "jsonb")
    private JsonNode transactionSnapshot;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "triggered_rules", nullable = false, columnDefinition = "jsonb")
    private JsonNode triggeredRules;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "limitations", nullable = false, columnDefinition = "jsonb")
    private JsonNode limitations;

    @Column(name = "evaluated_at", nullable = false)
    private Instant evaluatedAt;

    @Column(name = "correlation_id", length = 64)
    private String correlationId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Alert() {}

    public Alert(
            UUID transactionId,
            UUID riskResultId,
            UUID sourceEventId,
            String customerRef,
            Integer riskScore,
            RiskCategory  riskCategory,
            Integer rulesetVersion,
            JsonNode transactionSnapshot,
            JsonNode triggeredRules,
            JsonNode limitations,
            Instant evaluatedAt,
            String correlationId) {

        this.id = UUID.randomUUID();
        this.transactionId = transactionId;
        this.riskResultId = riskResultId;
        this.sourceEventId = sourceEventId;
        this.customerRef = customerRef;
        this.riskScore = riskScore;
        this.riskCategory = riskCategory;
        this.rulesetVersion = rulesetVersion;
        this.transactionSnapshot = transactionSnapshot;
        this.triggeredRules = triggeredRules;
        this.limitations = limitations;
        this.evaluatedAt = evaluatedAt;
        this.correlationId = correlationId;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getTransactionId() { return transactionId; }
    public UUID getRiskResultId() { return riskResultId; }
    public UUID getSourceEventId() { return sourceEventId; }
    public String getCustomerRef() { return customerRef; }
    public Integer getRiskScore() { return riskScore; }
    public RiskCategory  getRiskCategory() { return riskCategory; }
    public Integer getRulesetVersion() { return rulesetVersion; }
    public JsonNode getTransactionSnapshot() { return transactionSnapshot; }
    public JsonNode getTriggeredRules() { return triggeredRules; }
    public JsonNode getLimitations() { return limitations; }
    public Instant getEvaluatedAt() { return evaluatedAt; }
    public String getCorrelationId() { return correlationId; }
    public Instant getCreatedAt() { return createdAt; }

    public void setId(UUID id) {
        this.id = id;
    }

    public void setTransactionId(UUID transactionId) {
        this.transactionId = transactionId;
    }

    public void setRiskResultId(UUID riskResultId) {
        this.riskResultId = riskResultId;
    }

    public void setSourceEventId(UUID sourceEventId) {
        this.sourceEventId = sourceEventId;
    }

    public void setCustomerRef(String customerRef) {
        this.customerRef = customerRef;
    }

    public void setRiskScore(Integer riskScore) {
        this.riskScore = riskScore;
    }

    public void setRiskCategory(RiskCategory riskCategory) {
        this.riskCategory = riskCategory;
    }

    public void setRulesetVersion(Integer rulesetVersion) {
        this.rulesetVersion = rulesetVersion;
    }

    public void setTransactionSnapshot(JsonNode transactionSnapshot) {
        this.transactionSnapshot = transactionSnapshot;
    }

    public void setTriggeredRules(JsonNode triggeredRules) {
        this.triggeredRules = triggeredRules;
    }

    public void setLimitations(JsonNode limitations) {
        this.limitations = limitations;
    }

    public void setEvaluatedAt(Instant evaluatedAt) {
        this.evaluatedAt = evaluatedAt;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }


    
}