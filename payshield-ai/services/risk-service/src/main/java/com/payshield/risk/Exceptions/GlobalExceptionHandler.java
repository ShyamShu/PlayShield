package com.payshield.risk.Exceptions;

import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.payshield.risk.Exceptions.risk.DuplicateRiskResultException;
import com.payshield.risk.Exceptions.risk.RiskEvaluationException;
import com.payshield.risk.Exceptions.risk.RiskResultNotFoundException;
import com.payshield.risk.Exceptions.rules.ImmutableRulesetException;
import com.payshield.risk.Exceptions.rules.InvalidRuleConfigurationException;
import com.payshield.risk.Exceptions.rules.RuleDefinitionNotFoundException;
import com.payshield.risk.Exceptions.rules.RuleVersionNotFoundException;
import com.payshield.risk.Exceptions.ruleset.ActiveRulesetNotFoundException;
import com.payshield.risk.Exceptions.ruleset.InvalidRulesetConfigurationException;
import com.payshield.risk.Exceptions.ruleset.RulesetVersionNotFoundException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ==================== RISK EXCEPTIONS ====================

    @ExceptionHandler(RiskResultNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleRiskResultNotFound(
            RiskResultNotFoundException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                request
        );
    }

    @ExceptionHandler(DuplicateRiskResultException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateRiskResult(
            DuplicateRiskResultException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.CONFLICT,
                ex.getMessage(),
                request
        );
    }

    @ExceptionHandler(RiskEvaluationException.class)
    public ResponseEntity<ApiErrorResponse> handleRiskEvaluation(
            RiskEvaluationException ex,
            HttpServletRequest request) {

        log.error("Risk evaluation failed", ex);

        return response(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Risk evaluation failed",
                request
        );
    }

    // ==================== RULE EXCEPTIONS ====================

    @ExceptionHandler(RuleDefinitionNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleRuleDefinitionNotFound(
            RuleDefinitionNotFoundException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                request
        );
    }

    @ExceptionHandler(RuleVersionNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleRuleVersionNotFound(
            RuleVersionNotFoundException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                request
        );
    }

    @ExceptionHandler(InvalidRuleConfigurationException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidRuleConfiguration(
            InvalidRuleConfigurationException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.BAD_REQUEST,
                ex.getMessage(),
                request
        );
    }

    @ExceptionHandler(ImmutableRulesetException.class)
    public ResponseEntity<ApiErrorResponse> handleImmutableRuleset(
            ImmutableRulesetException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.CONFLICT,
                ex.getMessage(),
                request
        );
    }

    // ==================== RULESET EXCEPTIONS ====================

    @ExceptionHandler(RulesetVersionNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleRulesetNotFound(
            RulesetVersionNotFoundException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                request
        );
    }

    @ExceptionHandler(ActiveRulesetNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleActiveRulesetNotFound(
            ActiveRulesetNotFoundException ex,
            HttpServletRequest request) {

        log.error("No active ruleset available");

        return response(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Risk evaluation is temporarily unavailable",
                request
        );
    }

    @ExceptionHandler(InvalidRulesetConfigurationException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidRulesetConfiguration(
            InvalidRulesetConfigurationException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.BAD_REQUEST,
                ex.getMessage(),
                request
        );
    }

    // ==================== VALIDATION EXCEPTIONS ====================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, String> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        error -> error.getField(),
                        error -> error.getDefaultMessage() != null
                                ? error.getDefaultMessage()
                                : "Invalid value",
                        (first, second) -> first
                ));

        ApiErrorResponse body = ApiErrorResponse.validation(
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                "Request validation failed",
                request.getRequestURI(),
                errors
        );

        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.BAD_REQUEST,
                "Request validation failed",
                request
        );
    }

    // ==================== DATABASE EXCEPTIONS ====================

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        log.warn(
                "Database integrity violation on {}",
                request.getRequestURI(),
                ex
        );

        return response(
                HttpStatus.CONFLICT,
                "Request conflicts with existing data or database constraints",
                request
        );
    }

    // ==================== REQUEST EXCEPTIONS ====================

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingRequestHeader(
            MissingRequestHeaderException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.BAD_REQUEST,
                "Required header '" + ex.getHeaderName() + "' is missing",
                request
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidRequestBody(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.BAD_REQUEST,
                "Request contains invalid JSON or an unsupported enum value",
                request
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.BAD_REQUEST,
                "Invalid value provided for parameter: " + ex.getName(),
                request
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.METHOD_NOT_ALLOWED,
                "HTTP method not supported for this endpoint",
                request
        );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request) {

        return response(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Unsupported request media type",
                request
        );
    }

    // ==================== GLOBAL EXCEPTION ====================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(
            Exception ex,
            HttpServletRequest request) {

        log.error(
                "Unexpected error processing {}",
                request.getRequestURI(),
                ex
        );

        return response(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred",
                request
        );
    }

    // ==================== COMMON RESPONSE ====================

    private ResponseEntity<ApiErrorResponse> response(
            HttpStatus status,
            String message,
            HttpServletRequest request) {

        ApiErrorResponse body = ApiErrorResponse.of(
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(body);
    }
}