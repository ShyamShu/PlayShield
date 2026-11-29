package com.payshield.risk.Repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.risk.Entity.RuleVersion;

public interface  RuleVersionRepository extends JpaRepository<RuleVersion, UUID> {
    
}
