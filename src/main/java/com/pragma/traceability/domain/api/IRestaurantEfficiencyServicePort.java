package com.pragma.traceability.domain.api;

import com.pragma.traceability.domain.model.RestaurantEfficiency;

public interface IRestaurantEfficiencyServicePort {
    RestaurantEfficiency getEfficiency(long restaurantId);
}
