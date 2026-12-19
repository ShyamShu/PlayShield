
package com.payshield.risk.Entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.payshield.risk.Enums.RiskCategory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(
    name = "risk_results",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_risk_transaction",
            columnNames = "transaction_id"
        ),
        @UniqueConstraint(
            name = "uq_risk_source_event",
            columnNames = "source_event_id"
        )
    },
    indexes = {
        @Index(
            name = "ix_risk_category_time",
            columnList = "category, evaluated_at DESC"
        ),
        @Index(
            name = "ix_risk_customer",
            columnList = "customer_ref"
        )
    }
)
public class RiskResult {

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @NotNull
    @Column(name = "transaction_id", nullable = false, updatable = false)
    private UUID transactionId;

    @NotNull
    @Column(name = "source_event_id", nullable = false, updatable = false)
    private UUID sourceEventId;

    @NotBlank
    @Size(max = 64)
    @Column(name = "customer_ref", nullable = false, length = 64)
    private String customerRef;

    @NotNull
    @Min(0)
    @Max(100)
    @Column(name = "score", nullable = false)
    private Integer score;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 10)
    private RiskCategory category;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ruleset_version", nullable = false)
    private RulesetVersion rulesetVersion;

    @NotNull
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "limitations", nullable = false, columnDefinition = "jsonb")
    private JsonNode limitations = JsonNodeFactory.instance.arrayNode();

    @Size(max = 64)
    @Column(name = "correlation_id", length = 64)
    private String correlationId;

    @NotNull
    @Column(name = "evaluated_at", nullable = false, updatable = false)
    private Instant evaluatedAt;

    public RiskResult() {
    }

    public RiskResult(
            UUID transactionId,
            UUID sourceEventId,
            String customerRef,
            Integer score,
            RiskCategory category,
            RulesetVersion rulesetVersion,
            JsonNode limitations,
            String correlationId) {

        this.transactionId = transactionId;
        this.sourceEventId = sourceEventId;
        this.customerRef = customerRef;
        this.score = score;
        this.category = category;
        this.rulesetVersion = rulesetVersion;

        this.limitations = limitations != null
                ? limitations
                : JsonNodeFactory.instance.arrayNode();

        this.correlationId = correlationId;

        // Initialize immediately so the timestamp is available
        // before Hibernate executes the INSERT statement.
        this.evaluatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(UUID transactionId) {
        this.transactionId = transactionId;
    }

    public UUID getSourceEventId() {
        return sourceEventId;
    }

    public void setSourceEventId(UUID sourceEventId) {
        this.sourceEventId = sourceEventId;
    }

    public String getCustomerRef() {
        return customerRef;
    }

    public void setCustomerRef(String customerRef) {
        this.customerRef = customerRef;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public RiskCategory getCategory() {
        return category;
    }

    public void setCategory(RiskCategory category) {
        this.category = category;
    }

    public RulesetVersion getRulesetVersion() {
        return rulesetVersion;
    }

    public void setRulesetVersion(RulesetVersion rulesetVersion) {
        this.rulesetVersion = rulesetVersion;
    }

    public JsonNode getLimitations() {
        return limitations;
    }

    public void setLimitations(JsonNode limitations) {
        this.limitations = limitations != null
                ? limitations
                : JsonNodeFactory.instance.arrayNode();
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public Instant getEvaluatedAt() {
        return evaluatedAt;
    }

    public void setEvaluatedAt(Instant evaluatedAt) {
        this.evaluatedAt = evaluatedAt;
    }
}
