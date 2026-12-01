package com.pragma.traceability.application.handler;

import com.pragma.traceability.application.dto.request.RegisterTraceabilityEventRequestDto;

import com.pragma.traceability.application.dto.response.OrderTraceabilityResponseDto;
import com.pragma.traceability.application.dto.response.RestaurantEfficiencyResponseDto;

public interface ITraceabilityHandler {

    RestaurantEfficiencyResponseDto getEfficiency(long restaurantId);

    OrderTraceabilityResponseDto getOrderTraceability(long orderId, long customerId);

    void registerEvent(
            RegisterTraceabilityEventRequestDto request
    );
}