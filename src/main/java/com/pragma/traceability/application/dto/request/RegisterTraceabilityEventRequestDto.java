package com.pragma.traceability.application.dto.request;

import com.pragma.traceability.domain.model.OrderStatus;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.UUID;

public record RegisterTraceabilityEventRequestDto(

        @NotNull
        UUID eventId,

        @NotNull
        @Positive
        Long orderId,

        @NotNull
        @Positive
        Long customerId,

        @NotBlank
        @Email
        String customerEmail,

        @NotNull
        @Positive
        Long restaurantId,

        @NotNull
        Instant occurredAt,

        OrderStatus previousStatus,

        @NotNull
        OrderStatus newStatus,

        @Positive
        Long employeeId,

        @Email
        String employeeEmail
) {
}