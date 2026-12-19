package com.payshield.risk.Entity;


import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "ruleset_versions")
public class RulesetVersion {

    @Id
    @Column(name = "version_no", nullable = false, updatable = false)
    private Integer versionNo;

    @NotNull
    @Positive
    @Column(name = "medium_threshold", nullable = false)
    private Integer mediumThreshold;

    @NotNull
    @Positive
    @Column(name = "high_threshold", nullable = false)
    private Integer highThreshold;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Size(max = 500)
    @Column(name = "change_reason", length = 500)
    private String changeReason;

    public RulesetVersion() {
    }

    public RulesetVersion(
            Integer versionNo,
            Integer mediumThreshold,
            Integer highThreshold,
            UUID createdBy,
            String changeReason) {

        this.versionNo = versionNo;
        this.mediumThreshold = mediumThreshold;
        this.highThreshold = highThreshold;
        this.createdBy = createdBy;
        this.changeReason = changeReason;
    }

    @AssertTrue(message = "Invalid ruleset thresholds")
    public boolean isThresholdConfigurationValid() {
        if (mediumThreshold == null || highThreshold == null) {
            return true;
        }

        return mediumThreshold > 0
                && highThreshold > mediumThreshold
                && highThreshold <= 100;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public void setVersionNo(Integer versionNo) {
        this.versionNo = versionNo;
    }

    public Integer getMediumThreshold() {
        return mediumThreshold;
    }

    public void setMediumThreshold(Integer mediumThreshold) {
        this.mediumThreshold = mediumThreshold;
    }

    public Integer getHighThreshold() {
        return highThreshold;
    }

    public void setHighThreshold(Integer highThreshold) {
        this.highThreshold = highThreshold;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UUID createdBy) {
        this.createdBy = createdBy;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public void setChangeReason(String changeReason) {
        this.changeReason = changeReason;
    }
}