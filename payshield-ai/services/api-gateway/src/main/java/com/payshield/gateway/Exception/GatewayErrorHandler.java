
package com.payshield.gateway.Exception;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
@Component
public class GatewayErrorHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GatewayErrorHandler.class);

    /**
     * Handles connection failures and resource access failures
     * while communicating with downstream services.
     */
    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ApiErrorResponse> handleResourceAccessException(
            ResourceAccessException exception,
            HttpServletRequest request
    ) {

        if (containsTimeoutCause(exception)) {
            return buildTimeoutResponse(exception, request);
        }

        return buildServiceUnavailableResponse(exception, request);
    }

    /**
     * Handles direct connection failures.
     */
    @ExceptionHandler(ConnectException.class)
    public ResponseEntity<ApiErrorResponse> handleConnectException(
            ConnectException exception,
            HttpServletRequest request
    ) {

        return buildServiceUnavailableResponse(exception, request);
    }

    /**
     * Handles direct timeout failures.
     */
    @ExceptionHandler({
            SocketTimeoutException.class,
            HttpTimeoutException.class,
            TimeoutException.class
    })
    public ResponseEntity<ApiErrorResponse> handleTimeoutException(
            Exception exception,
            HttpServletRequest request
    ) {

        return buildTimeoutResponse(exception, request);
    }

    private ResponseEntity<ApiErrorResponse> buildServiceUnavailableResponse(
            Exception exception,
            HttpServletRequest request
    ) {

        log.error(
                "Downstream service unavailable. path={}, correlationId={}",
                request.getRequestURI(),
                MDC.get("correlationId")
        );

        ApiErrorResponse error = new ApiErrorResponse(
                503,
                "Service Unavailable",
                "DOWNSTREAM_SERVICE_UNAVAILABLE",
                "The requested service is temporarily unavailable. Please try again later.",
                request.getRequestURI(),
                MDC.get("correlationId")
        );

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(error);
    }

    private ResponseEntity<ApiErrorResponse> buildTimeoutResponse(
            Exception exception,
            HttpServletRequest request
    ) {

        log.error(
                "Downstream service timeout. path={}, correlationId={}",
                request.getRequestURI(),
                MDC.get("correlationId")
        );

        ApiErrorResponse error = new ApiErrorResponse(
                504,
                "Gateway Timeout",
                "DOWNSTREAM_SERVICE_TIMEOUT",
                "The downstream service did not respond within the allowed time.",
                request.getRequestURI(),
                MDC.get("correlationId")
        );

        return ResponseEntity
                .status(HttpStatus.GATEWAY_TIMEOUT)
                .body(error);
    }

    private boolean containsTimeoutCause(Throwable exception) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof SocketTimeoutException
                    || current instanceof HttpTimeoutException
                    || current instanceof TimeoutException) {
                return true;
            }

            current = current.getCause();
        }

        return false;
    }
}
