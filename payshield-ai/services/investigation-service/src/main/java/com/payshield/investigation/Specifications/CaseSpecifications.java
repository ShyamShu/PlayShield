package com.payshield.investigation.Specifications;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;

import com.payshield.investigation.Entity.InvestigationCase;
import com.payshield.investigation.Enums.CaseStatus;
import com.payshield.investigation.Enums.RiskCategory;

public final class CaseSpecifications {

    private CaseSpecifications() {
    }

    public static Specification<InvestigationCase> hasStatus(
            CaseStatus status) {

        return (root, query, cb) -> status == null
                ? cb.conjunction()
                : cb.equal(root.get("status"), status);
    }

    public static Specification<InvestigationCase> hasCategory(
            RiskCategory category) {

        return (root, query, cb) -> category == null
                ? cb.conjunction()
                : cb.equal(
                        root.join("alert").get("riskCategory"),
                        category
                );
    }

    public static Specification<InvestigationCase> hasCustomerRef(
            String customerRef) {

        return (root, query, cb) -> {

            if (customerRef == null || customerRef.isBlank()) {
                return cb.conjunction();
            }

            return cb.equal(
                    root.join("alert").get("customerRef"),
                    customerRef.trim()
            );
        };
    }

    public static Specification<InvestigationCase> assignedTo(
            UUID userId) {

        return (root, query, cb) -> userId == null
                ? cb.conjunction()
                : cb.equal(root.get("assignedTo"), userId);
    }

    public static Specification<InvestigationCase> unassigned(
            boolean onlyUnassigned) {

        return (root, query, cb) -> onlyUnassigned
                ? cb.isNull(root.get("assignedTo"))
                : cb.conjunction();
    }

    public static Specification<InvestigationCase> createdFrom(
            Instant from) {

        return (root, query, cb) -> from == null
                ? cb.conjunction()
                : cb.greaterThanOrEqualTo(
                        root.get("createdAt"),
                        from
                );
    }

    public static Specification<InvestigationCase> createdTo(
            Instant to) {

        return (root, query, cb) -> to == null
                ? cb.conjunction()
                : cb.lessThanOrEqualTo(
                        root.get("createdAt"),
                        to
                );
    }
}