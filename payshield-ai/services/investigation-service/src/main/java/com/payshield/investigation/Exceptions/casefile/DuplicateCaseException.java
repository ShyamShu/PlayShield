package com.payshield.investigation.Exceptions.casefile;


public class DuplicateCaseException extends RuntimeException {

    public DuplicateCaseException(String message) {
        super(message);
    }
}