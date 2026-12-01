package com.pragma.traceability.domain.exception;

public class TraceabilityEventConflictException
        extends RuntimeException {

    public TraceabilityEventConflictException() {
        super("Event ID already exists with different data");
    }
}