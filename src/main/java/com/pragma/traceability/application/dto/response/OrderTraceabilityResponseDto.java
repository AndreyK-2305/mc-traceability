package com.pragma.traceability.application.dto.response;

import com.pragma.traceability.domain.model.OrderStatus;

import java.util.List;

public record OrderTraceabilityResponseDto(
        Long orderId, OrderStatus status, List<RestaurantEfficiencyResponseDto.Transition> transitions
) {
}
