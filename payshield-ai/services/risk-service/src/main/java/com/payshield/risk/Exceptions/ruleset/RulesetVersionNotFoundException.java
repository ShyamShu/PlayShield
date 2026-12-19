package com.payshield.risk.Exceptions.ruleset;


public class RulesetVersionNotFoundException extends RuntimeException {

    public RulesetVersionNotFoundException(String message) {
        super(message);
    }

    public RulesetVersionNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
