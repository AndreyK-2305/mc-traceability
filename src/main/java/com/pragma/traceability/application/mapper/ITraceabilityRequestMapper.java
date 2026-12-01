package com.pragma.traceability.application.mapper;

import com.pragma.traceability.application.dto.request.RegisterTraceabilityEventRequestDto;
import com.pragma.traceability.domain.model.TraceabilityEvent;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ITraceabilityRequestMapper {

    TraceabilityEvent toDomain(
            RegisterTraceabilityEventRequestDto request
    );
}