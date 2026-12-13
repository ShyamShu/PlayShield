package com.payshield.risk.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.risk.Entity.RulesetVersion;

public interface RulesetVersionRepository
        extends JpaRepository<RulesetVersion, Integer> {

    Optional<RulesetVersion> findTopByOrderByVersionNoDesc();
}