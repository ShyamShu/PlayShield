package com.payshield.risk.Exceptions.ruleset;



public class InvalidRulesetConfigurationException extends RuntimeException {

    public InvalidRulesetConfigurationException(String message) {
        super(message);
    }

    public InvalidRulesetConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
