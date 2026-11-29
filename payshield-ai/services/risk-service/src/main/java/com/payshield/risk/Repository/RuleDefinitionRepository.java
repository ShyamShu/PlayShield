package com.payshield.risk.Repository;



import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.risk.Entity.RuleDefinition;

public interface RuleDefinitionRepository extends JpaRepository<RuleDefinition, String> {
    
}
