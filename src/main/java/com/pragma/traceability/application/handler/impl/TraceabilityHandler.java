package com.pragma.traceability.application.handler.impl;

import com.pragma.traceability.application.dto.request.RegisterTraceabilityEventRequestDto;
import com.pragma.traceability.application.handler.ITraceabilityHandler;
import com.pragma.traceability.application.mapper.ITraceabilityRequestMapper;
import com.pragma.traceability.domain.api.ITraceabilityServicePort;

import org.springframework.stereotype.Service;

@Service
public class TraceabilityHandler
        implements ITraceabilityHandler {

    private final ITraceabilityServicePort servicePort;

    private final ITraceabilityRequestMapper mapper;

    public TraceabilityHandler(
            ITraceabilityServicePort servicePort,
            ITraceabilityRequestMapper mapper
    ) {

        this.servicePort = servicePort;
        this.mapper = mapper;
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