
package com.payshield.investigation.Exceptions.casefile;

public class ConcurrentCaseModificationException extends RuntimeException {

    public ConcurrentCaseModificationException(String message) {
        super(message);
    }
}
