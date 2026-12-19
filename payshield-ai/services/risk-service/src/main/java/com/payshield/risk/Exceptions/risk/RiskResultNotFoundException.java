package com.payshield.risk.Exceptions.risk;


public class RiskResultNotFoundException extends RuntimeException {

    public RiskResultNotFoundException(String message) {
        super(message);
    }

    public RiskResultNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
