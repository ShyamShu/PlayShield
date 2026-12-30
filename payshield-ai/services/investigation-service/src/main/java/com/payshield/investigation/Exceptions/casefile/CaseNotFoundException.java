package com.payshield.investigation.Exceptions.casefile;


public class CaseNotFoundException extends RuntimeException {

    public CaseNotFoundException(String message) {
        super(message);
    }
}