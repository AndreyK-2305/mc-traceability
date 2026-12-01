package com.pragma.traceability.domain.usecase;

import com.pragma.traceability.domain.api.ITraceabilityServicePort;
import com.pragma.traceability.domain.exception.InvalidTraceabilityEventException;
import com.pragma.traceability.domain.exception.TraceabilityNotFoundException;
import com.pragma.traceability.domain.model.TraceabilityEvent;
import com.pragma.traceability.domain.spi.ITraceabilityPersistencePort;

import java.util.Comparator;
import java.util.List;

public class TraceabilityUseCase
        implements ITraceabilityServicePort {

    private final ITraceabilityPersistencePort persistencePort;

    public TraceabilityUseCase(
            ITraceabilityPersistencePort persistencePort
    ) {
        this.persistencePort = persistencePort;
    }

    @Override
    public void registerEvent(TraceabilityEvent event) {

        if (event == null) {
            throw new InvalidTraceabilityEventException(
                    "Traceability event is required"
            );
        }

        persistencePort.saveEvent(event);
    }

    @Override
    public List<TraceabilityEvent> getOrderTraceability(
            Long orderId,
            Long customerId
    ) {

        validateId(orderId, "Order");
        validateId(customerId, "Customer");

        List<TraceabilityEvent> events =
                persistencePort.findByOrderId(orderId);

        if (events.isEmpty()
                || events.stream().anyMatch(
                event -> !customerId.equals(
                        event.customerId()
                )
        )) {

            throw new TraceabilityNotFoundException();
        }

        return events.stream()
                .sorted(
                        Comparator
                                .comparing(TraceabilityEvent::occurredAt)
                                .thenComparingInt(event ->
                                        transitionOrder(event.newStatus())
                                )
                                .thenComparing(TraceabilityEvent::eventId)
                )
                .toList();
    }

    private static void validateId(Long id, String field) {

        if (id == null || id <= 0) {
            throw new InvalidTraceabilityEventException(
                    field + " ID must be positive"
            );
        }
    }

    private static int transitionOrder(
            com.pragma.traceability.domain.model.OrderStatus status
    ) {

        return switch (status) {
            case PENDING -> 0;
            case IN_PREPARATION, CANCELLED -> 1;
            case READY -> 2;
            case DELIVERED -> 3;
        };
    }
}