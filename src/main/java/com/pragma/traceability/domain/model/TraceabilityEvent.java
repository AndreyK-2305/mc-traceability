package com.pragma.traceability.domain.model;

import com.pragma.traceability.domain.exception.InvalidTraceabilityEventException;

import java.time.Instant;
import java.util.UUID;

public record TraceabilityEvent(

        UUID eventId,
        Long orderId,
        Long customerId,
        String customerEmail,
        Long restaurantId,
        Instant occurredAt,
        OrderStatus previousStatus,
        OrderStatus newStatus,
        Long employeeId,
        String employeeEmail

) {

    public TraceabilityEvent {

        if (eventId == null) {
            throw new InvalidTraceabilityEventException(
                    "Event ID is required"
            );
        }

        validateId(orderId, "Order");
        validateId(customerId, "Customer");
        validateId(restaurantId, "Restaurant");

        if (customerEmail == null || customerEmail.isBlank()) {
            throw new InvalidTraceabilityEventException(
                    "Customer email is required"
            );
        }

        if (occurredAt == null) {
            throw new InvalidTraceabilityEventException(
                    "Event date is required"
            );
        }

        if (newStatus == null) {
            throw new InvalidTraceabilityEventException(
                    "New status is required"
            );
        }

        validateTransition(previousStatus, newStatus);

        validateEmployee(employeeId, employeeEmail, newStatus);
    }

    private static void validateId(Long id, String field) {

        if (id == null || id <= 0) {
            throw new InvalidTraceabilityEventException(
                    field + " ID must be positive"
            );
        }
    }

    private static void validateTransition(
            OrderStatus previous,
            OrderStatus current
    ) {

        boolean valid = switch (current) {

            case PENDING -> previous == null;

            case IN_PREPARATION, CANCELLED ->
                    previous == OrderStatus.PENDING;

            case READY ->
                    previous == OrderStatus.IN_PREPARATION;

            case DELIVERED ->
                    previous == OrderStatus.READY;
        };

        if (!valid) {
            throw new InvalidTraceabilityEventException(
                    "Invalid order status transition"
            );
        }
    }

    private static void validateEmployee(
            Long employeeId,
            String employeeEmail,
            OrderStatus status
    ) {

        if (status == OrderStatus.PENDING
                || status == OrderStatus.CANCELLED) {

            if (employeeId != null || employeeEmail != null) {
                throw new InvalidTraceabilityEventException(
                        "Order must not have an assigned employee"
                );
            }

            return;
        }

        validateId(employeeId, "Employee");

        if (employeeEmail == null || employeeEmail.isBlank()) {
            throw new InvalidTraceabilityEventException(
                    "Employee email is required"
            );
        }
    }
}