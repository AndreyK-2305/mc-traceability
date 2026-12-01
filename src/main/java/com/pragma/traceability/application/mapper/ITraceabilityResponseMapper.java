package com.pragma.traceability.application.mapper;

import com.pragma.traceability.application.dto.response.RestaurantEfficiencyResponseDto;
import com.pragma.traceability.domain.model.RestaurantEfficiency;
import com.pragma.traceability.domain.model.TraceabilityEvent;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ITraceabilityResponseMapper {
    RestaurantEfficiencyResponseDto toResponse(RestaurantEfficiency efficiency);

    RestaurantEfficiencyResponseDto.Transition toTransition(TraceabilityEvent event);
}
