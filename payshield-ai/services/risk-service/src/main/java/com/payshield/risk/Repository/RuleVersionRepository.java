package com.payshield.risk.Repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.risk.Entity.RuleVersion;

public interface RuleVersionRepository
        extends JpaRepository<RuleVersion, UUID> {

    List<RuleVersion> findByRulesetVersion_VersionNo(
            Integer versionNo
    );

    List<RuleVersion> findByRulesetVersion_VersionNoAndActiveTrue(
            Integer versionNo
    );
}