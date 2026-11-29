package com.payshield.risk.Exceptions.risk;


public class DuplicateRiskResultException extends RuntimeException {

    public DuplicateRiskResultException(String message) {
        super(message);
    }

    public DuplicateRiskResultException(String message, Throwable cause) {
        super(message, cause);
    }
}