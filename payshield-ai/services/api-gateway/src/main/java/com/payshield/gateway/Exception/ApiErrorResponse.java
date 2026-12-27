package com.payshield.gateway.Exception;

public record ApiErrorResponse(
        int status,
        String error,
        String code,
        String message,
        String path,
        String correlationId
) {
}