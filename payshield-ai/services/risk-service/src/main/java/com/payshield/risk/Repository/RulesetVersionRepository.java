package com.payshield.risk.Repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.risk.Entity.RulesetVersion;

public interface RulesetVersionRepository extends JpaRepository<RulesetVersion, Long> {
    
}
