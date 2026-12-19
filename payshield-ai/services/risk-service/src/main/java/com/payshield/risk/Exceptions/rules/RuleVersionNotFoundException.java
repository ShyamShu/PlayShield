package com.payshield.risk.Exceptions.rules;


public class RuleVersionNotFoundException extends RuntimeException {

    public RuleVersionNotFoundException(String message) {
        super(message);
    }

    public RuleVersionNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
