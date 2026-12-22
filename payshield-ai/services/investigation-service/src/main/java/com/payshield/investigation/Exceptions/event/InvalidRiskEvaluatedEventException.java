package com.payshield.investigation.Exceptions.event;

public class InvalidRiskEvaluatedEventException extends RuntimeException {

    public InvalidRiskEvaluatedEventException(String message) {
        super(message);
    }

    public InvalidRiskEvaluatedEventException(
            String message,
            Throwable cause) {
        super(message, cause);
    }
}