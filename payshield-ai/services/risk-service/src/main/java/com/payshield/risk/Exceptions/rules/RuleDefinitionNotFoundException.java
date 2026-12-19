package com.payshield.risk.Exceptions.rules;


public class RuleDefinitionNotFoundException extends RuntimeException {

    public RuleDefinitionNotFoundException(String message) {
        super(message);
    }

    public RuleDefinitionNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
