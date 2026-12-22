
package com.payshield.risk.Repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.risk.Entity.TriggeredRule;

public interface TriggeredRuleRepository
        extends JpaRepository<TriggeredRule, UUID> {

    List<TriggeredRule> findByRiskResult_Id(UUID riskResultId);
}
