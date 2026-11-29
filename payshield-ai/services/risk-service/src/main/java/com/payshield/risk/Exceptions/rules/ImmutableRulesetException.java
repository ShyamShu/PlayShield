package com.payshield.risk.Exceptions.rules;


public class ImmutableRulesetException extends RuntimeException {

    public ImmutableRulesetException(String message) {
        super(message);
    }

    public ImmutableRulesetException(String message, Throwable cause) {
        super(message, cause);
    }
}
