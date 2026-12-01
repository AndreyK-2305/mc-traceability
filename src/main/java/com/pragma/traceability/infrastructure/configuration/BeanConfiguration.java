package com.pragma.traceability.infrastructure.configuration;

import com.pragma.traceability.domain.api.ITraceabilityServicePort;
import com.pragma.traceability.domain.spi.ITraceabilityPersistencePort;
import com.pragma.traceability.domain.usecase.TraceabilityUseCase;

import com.pragma.traceability.domain.api.IRestaurantEfficiencyServicePort;
import com.pragma.traceability.domain.usecase.RestaurantEfficiencyUseCase;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfiguration {

    @Bean
    public IRestaurantEfficiencyServicePort restaurantEfficiencyServicePort(ITraceabilityPersistencePort persistence) {
        return new RestaurantEfficiencyUseCase(persistence);
    }

    @Bean
    public ITraceabilityServicePort traceabilityServicePort(
            ITraceabilityPersistencePort persistencePort
    ) {

        return new TraceabilityUseCase(persistencePort);
    }
}