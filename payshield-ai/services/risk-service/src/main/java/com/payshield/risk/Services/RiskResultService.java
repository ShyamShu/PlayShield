package com.payshield.risk.Services;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.payshield.risk.DTO.Response.RiskDashboardResponse;
import com.payshield.risk.DTO.Response.RiskDashboardStats;
import com.payshield.risk.DTO.Response.RiskResultResponse;
import com.payshield.risk.DTO.Response.RiskResultSearchResponse;
import com.payshield.risk.DTO.Response.RiskResultSummaryResponse;
import com.payshield.risk.DTO.Response.TransactionSnapshotResponse;
import com.payshield.risk.DTO.Response.TriggeredRuleResponse;
import com.payshield.risk.Entity.RiskResult;
import com.payshield.risk.Entity.TransactionHistory;
import com.payshield.risk.Entity.TriggeredRule;
import com.payshield.risk.Enums.RiskCategory;
import com.payshield.risk.Exceptions.risk.RiskResultNotFoundException;
import com.payshield.risk.Repository.RiskResultRepository;
import com.payshield.risk.Repository.TransactionHistoryRepository;
import com.payshield.risk.Repository.TriggeredRuleRepository;
import com.payshield.risk.Specifications.RiskResultSpecification;

import tools.jackson.databind.ObjectMapper;

@Service
public class RiskResultService {

    private final RiskResultRepository riskResultRepository;
    private final TriggeredRuleRepository triggeredRuleRepository;
    private final TransactionHistoryRepository transactionHistoryRepository;

    private final ObjectMapper objectMapper;
    private static final int MAX_PAGE_SIZE = 100;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "evaluatedAt",
            "score",
            "customerRef",
            "category"
    );

    public RiskResultService(
            RiskResultRepository riskResultRepository,
            TriggeredRuleRepository triggeredRuleRepository,
            TransactionHistoryRepository transactionHistoryRepository,
            ObjectMapper objectMapper) {

        this.riskResultRepository = riskResultRepository;
        this.triggeredRuleRepository = triggeredRuleRepository;
        this.transactionHistoryRepository = transactionHistoryRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public RiskResultResponse getRiskResult(UUID transactionId) {

        // 1. Find risk result using transaction ID.
        RiskResult riskResult = riskResultRepository
                .findByTransactionId(transactionId)
                .orElseThrow(() -> new RiskResultNotFoundException(
                        "Risk result not found for transaction: " + transactionId
                ));

        // 2. Find original transaction details.
        TransactionHistory transaction = transactionHistoryRepository
                .findById(transactionId)
                .orElseThrow(() -> new IllegalStateException(
                        "Transaction history missing for transaction: " + transactionId
                ));

        // 3. Find all rules triggered during risk evaluation.
        List<TriggeredRule> triggeredRules
                = triggeredRuleRepository.findByRiskResult_Id(riskResult.getId());

        // 4. Convert transaction entity into response DTO.
        TransactionSnapshotResponse transactionResponse
                = mapTransaction(transaction);

        // 5. Convert triggered rule entities into response DTOs.
        List<TriggeredRuleResponse> triggeredRuleResponses
                = triggeredRules.stream()
                        .map(this::mapTriggeredRule)
                        .toList();

        // 6. Build the final response.
        return new RiskResultResponse(
                riskResult.getTransactionId(),
                riskResult.getCustomerRef(),
                riskResult.getSourceEventId(),
                riskResult.getId(),
                riskResult.getScore(),
                riskResult.getCategory(),
                riskResult.getRulesetVersion().getVersionNo(),
                riskResult.getEvaluatedAt(),
                riskResult.getCorrelationId(),
                convertJson(riskResult.getLimitations()),
                transactionResponse,
                triggeredRuleResponses
        );
    }

    private TransactionSnapshotResponse mapTransaction(
            TransactionHistory transaction) {

        return new TransactionSnapshotResponse(
                transaction.getTransactionId(),
                transaction.getMerchantRef(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getTransactionType(),
                transaction.getPaymentStatus(),
                transaction.getChannel(),
                transaction.getDeviceRef(),
                transaction.getOccurredAt()
        );
    }

    private TriggeredRuleResponse mapTriggeredRule(
            TriggeredRule triggeredRule) {

        return new TriggeredRuleResponse(
                triggeredRule.getRuleDefinition().getCode(),
                triggeredRule.getRuleDefinition().getName(),
                triggeredRule.getRuleDefinition().getDescription(),
                triggeredRule.getSeverity(),
                triggeredRule.getPoints(),
                convertJson(triggeredRule.getEvidence())
        );
    }

    private tools.jackson.databind.JsonNode convertJson(
            com.fasterxml.jackson.databind.JsonNode source) {

        if (source == null) {
            return tools.jackson.databind.node.JsonNodeFactory.instance.nullNode();
        }

        return objectMapper.readTree(source.toString());
    }

    public RiskResultSearchResponse searchRiskResults(
            RiskCategory category,
            String customerRef,
            Integer minScore,
            Integer maxScore,
            Instant from,
            Instant to,
            int page,
            int size,
            String sortBy,
            Sort.Direction direction
    ) {

        validateSearchParameters(
                minScore, maxScore, from, to,
                page, size, sortBy
        );

        var specification = RiskResultSpecification.withFilters(
                category,
                customerRef,
                minScore,
                maxScore,
                from,
                to
        );

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(direction, sortBy)
        );

        Page<RiskResult> resultPage
                = riskResultRepository.findAll(specification, pageable);

        List<RiskResultSummaryResponse> content
                = resultPage.getContent()
                        .stream()
                        .map(this::mapToSummary)
                        .toList();

        return new RiskResultSearchResponse(
                content,
                resultPage.getNumber(),
                resultPage.getSize(),
                resultPage.getTotalElements(),
                resultPage.getTotalPages(),
                resultPage.isFirst(),
                resultPage.isLast()
        );
    }

    private void validateSearchParameters(
            Integer minScore,
            Integer maxScore,
            Instant from,
            Instant to,
            int page,
            int size,
            String sortBy
    ) {

        if (minScore != null && (minScore < 0 || minScore > 100)) {
            throw new IllegalArgumentException(
                    "minScore must be between 0 and 100"
            );
        }

        if (maxScore != null && (maxScore < 0 || maxScore > 100)) {
            throw new IllegalArgumentException(
                    "maxScore must be between 0 and 100"
            );
        }

        if (minScore != null && maxScore != null
                && minScore > maxScore) {
            throw new IllegalArgumentException(
                    "minScore cannot be greater than maxScore"
            );
        }

        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "from cannot be later than to"
            );
        }

        if (page < 0) {
            throw new IllegalArgumentException(
                    "page cannot be negative"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "size must be between 1 and 100"
            );
        }

        if (sortBy == null || !ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid sortBy field. Allowed fields: "
                    + ALLOWED_SORT_FIELDS
            );
        }
    }

    private RiskResultSummaryResponse mapToSummary(RiskResult result) {

        return new RiskResultSummaryResponse(
                result.getTransactionId(),
                result.getCustomerRef(),
                result.getScore(),
                result.getCategory(),
                result.getRulesetVersion().getVersionNo(),
                result.getEvaluatedAt()
        );
    }

    public RiskDashboardResponse getDashboardStats(
            Instant from,
            Instant to
    ) {

        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "from cannot be later than to"
            );
        }

        RiskDashboardStats stats;

        if (from == null && to == null) {

            stats = riskResultRepository.getDashboardStats();

        } else {

            Instant effectiveFrom = from != null
                    ? from
                    : Instant.parse("1970-01-01T00:00:00Z");

            Instant effectiveTo = to != null
                    ? to
                    : Instant.parse("9999-12-31T23:59:59Z");

            stats = riskResultRepository.getDashboardStatsByDateRange(
                    effectiveFrom,
                    effectiveTo
            );
        }

        Long total = stats.getTotalTransactions();
        Long high = stats.getHighRiskTransactions();

        double highRiskPercentage = total == 0
                ? 0.0
                : (high * 100.0) / total;

        if (total > 0) {
            highRiskPercentage = (high * 100.0) / total;
        }

        highRiskPercentage
                = Math.round(highRiskPercentage * 100.0) / 100.0;

        return new RiskDashboardResponse(
                total,
                high,
                stats.getMediumRiskTransactions(),
                stats.getLowRiskTransactions(),
                stats.getAverageRiskScore(),
                highRiskPercentage
        );
    }

}
