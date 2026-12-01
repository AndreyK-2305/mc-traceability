package com.pragma.traceability.domain.spi;

import com.pragma.traceability.domain.model.TraceabilityEvent;

import java.util.List;

public interface ITraceabilityPersistencePort {

    void saveEvent(TraceabilityEvent event);

    List<TraceabilityEvent> findByOrderId(Long orderId);

    List<TraceabilityEvent> findByRestaurantId(long restaurantId);
}