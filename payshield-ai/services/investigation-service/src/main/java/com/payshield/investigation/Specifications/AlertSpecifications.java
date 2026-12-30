package com.payshield.investigation.Specifications;

import java.time.Instant;

import org.springframework.data.jpa.domain.Specification;

import com.payshield.investigation.Entity.Alert;
import com.payshield.investigation.Enums.RiskCategory;

public final class AlertSpecifications {

    private AlertSpecifications() {
    }

    public static Specification<Alert> hasCategory(RiskCategory category) {

        return (root, query, criteriaBuilder) -> {

            if (category == null) {
                return criteriaBuilder.conjunction();
            }

            return criteriaBuilder.equal(
                    root.get("riskCategory"),
                    category
            );
        };
    }

    public static Specification<Alert> hasCustomerRef(String customerRef) {

        return (root, query, criteriaBuilder) -> {

            if (customerRef == null || customerRef.isBlank()) {
                return criteriaBuilder.conjunction();
            }

            return criteriaBuilder.equal(
                    root.get("customerRef"),
                    customerRef.trim()
            );
        };
    }

    public static Specification<Alert> evaluatedFrom(Instant from) {

        return (root, query, criteriaBuilder) -> {

            if (from == null) {
                return criteriaBuilder.conjunction();
            }

            return criteriaBuilder.greaterThanOrEqualTo(
                    root.get("evaluatedAt"),
                    from
            );
        };
    }

    public static Specification<Alert> evaluatedTo(Instant to) {

        return (root, query, criteriaBuilder) -> {

            if (to == null) {
                return criteriaBuilder.conjunction();
            }

            return criteriaBuilder.lessThanOrEqualTo(
                    root.get("evaluatedAt"),
                    to
            );
        };
    }
}