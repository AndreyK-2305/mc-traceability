package com.pragma.traceability.application.handler.impl;

import com.pragma.traceability.application.dto.request.RegisterTraceabilityEventRequestDto;
import com.pragma.traceability.application.handler.ITraceabilityHandler;
import com.pragma.traceability.application.mapper.ITraceabilityRequestMapper;
import com.pragma.traceability.domain.api.ITraceabilityServicePort;

import com.pragma.traceability.application.dto.response.OrderTraceabilityResponseDto;
import com.pragma.traceability.application.dto.response.RestaurantEfficiencyResponseDto;
import com.pragma.traceability.application.mapper.ITraceabilityResponseMapper;
import com.pragma.traceability.domain.api.IRestaurantEfficiencyServicePort;
import com.pragma.traceability.domain.model.TraceabilityEvent;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TraceabilityHandler
        implements ITraceabilityHandler {

    private final ITraceabilityServicePort servicePort;

    private final ITraceabilityRequestMapper mapper;
    private final IRestaurantEfficiencyServicePort efficiencyService;
    private final ITraceabilityResponseMapper responseMapper;

    public TraceabilityHandler(
            ITraceabilityServicePort servicePort,
            ITraceabilityRequestMapper mapper,
            IRestaurantEfficiencyServicePort efficiencyService,
            ITraceabilityResponseMapper responseMapper
    ) {

        this.servicePort = servicePort;
        this.mapper = mapper;
        this.efficiencyService = efficiencyService;
        this.responseMapper = responseMapper;
    }

    @Override
    public RestaurantEfficiencyResponseDto getEfficiency(long restaurantId) {
        return responseMapper.toResponse(efficiencyService.getEfficiency(restaurantId));
    }

    @Override
    public OrderTraceabilityResponseDto getOrderTraceability(long orderId, long customerId) {
        List<TraceabilityEvent> events = servicePort.getOrderTraceability(orderId, customerId);
        return new OrderTraceabilityResponseDto(orderId, events.getLast().newStatus(),
                events.stream().map(responseMapper::toTransition).toList());
    }

    @Override
    public void registerEvent(
            RegisterTraceabilityEventRequestDto request
    ) {

        servicePort.registerEvent(
                mapper.toDomain(request)
        );
    }
}