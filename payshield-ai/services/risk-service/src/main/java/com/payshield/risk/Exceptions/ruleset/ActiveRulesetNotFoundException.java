package com.payshield.risk.Exceptions.ruleset;


public class ActiveRulesetNotFoundException extends RuntimeException {

    public ActiveRulesetNotFoundException(String message) {
        super(message);
    }

    public ActiveRulesetNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
