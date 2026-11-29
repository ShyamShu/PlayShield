package com.payshield.risk.Repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.risk.Entity.RiskResult;

public interface RiskResultRepository extends JpaRepository<RiskResult, UUID> {
    
}
