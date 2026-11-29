package com.payshield.risk.Exceptions.rules;


public class InvalidRuleConfigurationException extends RuntimeException {

    public InvalidRuleConfigurationException(String message) {
        super(message);
    }

    public InvalidRuleConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
