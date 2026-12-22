package com.payshield.risk.Specifications;



import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.payshield.risk.Entity.RiskResult;
import com.payshield.risk.Enums.RiskCategory;

import jakarta.persistence.criteria.Predicate;

public class RiskResultSpecification {

    private RiskResultSpecification() {
        // Utility class
    }

    public static Specification<RiskResult> withFilters(
            RiskCategory category,
            String customerRef,
            Integer minScore,
            Integer maxScore,
            Instant from,
            Instant to
    ) {

        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            // Filter by risk category
            if (category != null) {
                predicates.add(
                    criteriaBuilder.equal(
                        root.get("category"),
                        category
                    )
                );
            }

            // Filter by customer reference
            if (customerRef != null && !customerRef.isBlank()) {
                predicates.add(
                    criteriaBuilder.equal(
                        root.get("customerRef"),
                        customerRef.trim()
                    )
                );
            }

            // Minimum risk score
            if (minScore != null) {
                predicates.add(
                    criteriaBuilder.greaterThanOrEqualTo(
                        root.get("score"),
                        minScore
                    )
                );
            }

            // Maximum risk score
            if (maxScore != null) {
                predicates.add(
                    criteriaBuilder.lessThanOrEqualTo(
                        root.get("score"),
                        maxScore
                    )
                );
            }

            // Evaluated from this timestamp
            if (from != null) {
                predicates.add(
                    criteriaBuilder.greaterThanOrEqualTo(
                        root.get("evaluatedAt"),
                        from
                    )
                );
            }

            // Evaluated until this timestamp
            if (to != null) {
                predicates.add(
                    criteriaBuilder.lessThanOrEqualTo(
                        root.get("evaluatedAt"),
                        to
                    )
                );
            }

            return criteriaBuilder.and(
                predicates.toArray(new Predicate[0])
            );
        };
    }
}

