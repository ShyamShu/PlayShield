package com.payshield.risk.Entity;


import com.fasterxml.jackson.databind.JsonNode;
import com.payshield.risk.Enums.RuleSeverity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(
    name = "triggered_rules",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_triggered_once",
            columnNames = {"risk_result_id", "rule_code"}
        )
    }
)
public class TriggeredRule {

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "risk_result_id", nullable = false)
    private RiskResult riskResult;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_code", nullable = false)
    private RuleDefinition ruleDefinition;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 10)
    private RuleSeverity severity;

    @NotNull
    @Min(0)
    @Max(100)
    @Column(name = "points", nullable = false)
    private Integer points;

    @NotNull
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evidence", nullable = false, columnDefinition = "jsonb")
    private JsonNode evidence;

    public TriggeredRule() {
    }

    public TriggeredRule(
            RiskResult riskResult,
            RuleDefinition ruleDefinition,
            RuleSeverity severity,
            Integer points,
            JsonNode evidence) {

        this.riskResult = riskResult;
        this.ruleDefinition = ruleDefinition;
        this.severity = severity;
        this.points = points;
        this.evidence = evidence;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public RiskResult getRiskResult() {
        return riskResult;
    }

    public void setRiskResult(RiskResult riskResult) {
        this.riskResult = riskResult;
    }

    public RuleDefinition getRuleDefinition() {
        return ruleDefinition;
    }

    public void setRuleDefinition(RuleDefinition ruleDefinition) {
        this.ruleDefinition = ruleDefinition;
    }

    public RuleSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(RuleSeverity severity) {
        this.severity = severity;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public JsonNode getEvidence() {
        return evidence;
    }

    public void setEvidence(JsonNode evidence) {
        this.evidence = evidence;
    }
}