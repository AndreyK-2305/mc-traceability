package com.pragma.traceability.domain.exception;

public class TraceabilityNotFoundException
        extends RuntimeException {

    public TraceabilityNotFoundException() {
        super("Order traceability not found");
    }
}