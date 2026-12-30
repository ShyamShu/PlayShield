package com.payshield.investigation.Services;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.payshield.investigation.DTO.Response.AlertDetailResponse;
import com.payshield.investigation.DTO.Response.AlertResponse;
import com.payshield.investigation.DTO.Response.PageResponse;
import com.payshield.investigation.Entity.Alert;
import com.payshield.investigation.Enums.RiskCategory;
import com.payshield.investigation.Repository.AlertRepository;
import com.payshield.investigation.Specifications.AlertSpecifications;

@Service
public class AlertService {

    private final AlertRepository alertRepository;

    @Value("${payshield.investigation.max-page-size:100}")
    private int maxPageSize;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt",
            "evaluatedAt",
            "riskScore",
            "riskCategory"
    );

    public AlertService(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<AlertResponse> getAlerts(
            RiskCategory category,
            String customerRef,
            Instant from,
            Instant to,
            int page,
            int size,
            String sortBy,
            String direction) {

        validateDateRange(from, to);

        Pageable pageable = createPageable(
                page,
                size,
                sortBy,
                direction
        );

        Specification<Alert> specification =
                AlertSpecifications.hasCategory(category)
                        .and(AlertSpecifications.hasCustomerRef(customerRef))
                        .and(AlertSpecifications.evaluatedFrom(from))
                        .and(AlertSpecifications.evaluatedTo(to));

        Page<AlertResponse> result = alertRepository
                .findAll(specification, pageable)
                .map(this::toAlertResponse);

        return new PageResponse<>(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast()
        );
    }

    @Transactional(readOnly = true)
    public AlertDetailResponse getAlertById(UUID alertId) {

        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alert not found"
                ));

        return toAlertDetailResponse(alert);
    }

    private Pageable createPageable(
            int page,
            int size,
            String sortBy,
            String direction) {

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be zero or greater"
            );
        }

        if (size <= 0 || size > maxPageSize) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and " + maxPageSize
            );
        }

        String field = (sortBy == null || sortBy.isBlank())
                ? "evaluatedAt"
                : sortBy.trim();

        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sort field: " + field
            );
        }

        Sort.Direction sortDirection;

        try {
            sortDirection = (direction == null || direction.isBlank())
                    ? Sort.Direction.DESC
                    : Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Direction must be ASC or DESC"
            );
        }

        Sort sort = Sort.by(sortDirection, field);

        return PageRequest.of(page, size, sort);
    }

    private void validateDateRange(Instant from, Instant to) {

        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "'from' must not be after 'to'"
            );
        }
    }

    private AlertResponse toAlertResponse(Alert alert) {

        return new AlertResponse(
                alert.getId(),
                alert.getTransactionId(),
                alert.getRiskResultId(),
                alert.getCustomerRef(),
                alert.getRiskScore(),
                alert.getRiskCategory(),
                alert.getRulesetVersion(),
                alert.getEvaluatedAt(),
                alert.getCorrelationId(),
                alert.getCreatedAt()
        );
    }

    private AlertDetailResponse toAlertDetailResponse(Alert alert) {

        return new AlertDetailResponse(
                alert.getId(),
                alert.getTransactionId(),
                alert.getRiskResultId(),
                alert.getSourceEventId(),
                alert.getCustomerRef(),
                alert.getRiskScore(),
                alert.getRiskCategory(),
                alert.getRulesetVersion(),
                alert.getTransactionSnapshot(),
                alert.getTriggeredRules(),
                alert.getLimitations(),
                alert.getEvaluatedAt(),
                alert.getCorrelationId(),
                alert.getCreatedAt()
        );
    }
}
