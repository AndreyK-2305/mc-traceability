package com.pragma.traceability.application.handler;

import com.pragma.traceability.application.dto.request.RegisterTraceabilityEventRequestDto;

public interface ITraceabilityHandler {

    void registerEvent(
            RegisterTraceabilityEventRequestDto request
    );
}