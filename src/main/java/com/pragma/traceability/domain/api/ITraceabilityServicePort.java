package com.pragma.traceability.domain.api;

import com.pragma.traceability.domain.model.TraceabilityEvent;

import java.util.List;

public interface ITraceabilityServicePort {

    void registerEvent(TraceabilityEvent event);

    List<TraceabilityEvent> getOrderTraceability(
            Long orderId,
            Long customerId
    );
}