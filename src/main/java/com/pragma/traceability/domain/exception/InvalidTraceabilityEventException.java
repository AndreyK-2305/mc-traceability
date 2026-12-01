package com.pragma.traceability.domain.exception;

public class InvalidTraceabilityEventException
        extends RuntimeException {

    public InvalidTraceabilityEventException(String message) {
        super(message);
    }
}