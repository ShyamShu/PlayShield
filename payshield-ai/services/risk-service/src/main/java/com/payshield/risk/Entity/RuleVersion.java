package com.payshield.risk.Entity;

import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import com.fasterxml.jackson.databind.JsonNode;
import com.payshield.risk.Enums.RuleSeverity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(
    name = "rule_versions",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_rule_per_ruleset",
            columnNames = {"ruleset_version", "rule_code"}
        )
    }
)
public class RuleVersion {

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ruleset_version", nullable = false)
    private RulesetVersion rulesetVersion;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_code", nullable = false)
    private RuleDefinition ruleDefinition;

    @NotNull
    @Column(name = "active", nullable = false)
    private Boolean active;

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
    @Column(name = "params", nullable = false, columnDefinition = "jsonb")
    private JsonNode params;

    public RuleVersion() {
    }

    public RuleVersion(
            RulesetVersion rulesetVersion,
            RuleDefinition ruleDefinition,
            Boolean active,
            RuleSeverity severity,
            Integer points,
            JsonNode params) {

        this.rulesetVersion = rulesetVersion;
        this.ruleDefinition = ruleDefinition;
        this.active = active;
        this.severity = severity;
        this.points = points;
        this.params = params;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public RulesetVersion getRulesetVersion() {
        return rulesetVersion;
    }

    public void setRulesetVersion(RulesetVersion rulesetVersion) {
        this.rulesetVersion = rulesetVersion;
    }

    public RuleDefinition getRuleDefinition() {
        return ruleDefinition;
    }

    public void setRuleDefinition(RuleDefinition ruleDefinition) {
        this.ruleDefinition = ruleDefinition;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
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

    public JsonNode getParams() {
        return params;
    }

    public void setParams(JsonNode params) {
        this.params = params;
    }
}
