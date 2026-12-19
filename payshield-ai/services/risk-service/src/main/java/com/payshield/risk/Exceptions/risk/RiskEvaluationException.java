package com.payshield.risk.Exceptions.risk;


public class RiskEvaluationException extends RuntimeException {

    public RiskEvaluationException(String message) {
        super(message);
    }

    public RiskEvaluationException(String message, Throwable cause) {
        super(message, cause);
    }
}
