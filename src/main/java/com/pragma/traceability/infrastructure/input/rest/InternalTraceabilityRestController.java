package com.pragma.traceability.infrastructure.input.rest;

import com.pragma.traceability.application.dto.request.RegisterTraceabilityEventRequestDto;
import com.pragma.traceability.application.handler.ITraceabilityHandler;

import com.pragma.traceability.application.dto.response.OrderTraceabilityResponseDto;
import com.pragma.traceability.application.dto.response.RestaurantEfficiencyResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/traceability")
@Tag(
        name = "Internal Traceability",
        description = "Internal order event ingestion and queries"
)
public class InternalTraceabilityRestController {

    private final ITraceabilityHandler handler;

    public InternalTraceabilityRestController(
            ITraceabilityHandler handler
    ) {

        this.handler = handler;
    }

    @GetMapping("/restaurants/{restaurantId}/efficiency")
    @Operation(summary = "Read restaurant order efficiency",
            security = @SecurityRequirement(name = "internalServiceToken"))
    @ApiResponse(responseCode = "200", description = "Restaurant efficiency, including empty history")
    @ApiResponse(responseCode = "400", description = "Invalid restaurant ID")
    @ApiResponse(responseCode = "401", description = "Missing or invalid service token")
    public RestaurantEfficiencyResponseDto getEfficiency(@PathVariable("restaurantId") long restaurantId) {
        return handler.getEfficiency(restaurantId);
    }

    @GetMapping("/orders/{orderId}")
    @Operation(summary = "Read order history scoped to the authenticated customer",
            security = @SecurityRequirement(name = "internalServiceToken"))
    @ApiResponse(responseCode = "200", description = "Order history")
    @ApiResponse(responseCode = "400", description = "Invalid order or customer ID")
    @ApiResponse(responseCode = "401", description = "Missing or invalid service token")
    @ApiResponse(responseCode = "404", description = "History missing or belongs to another customer")
    public OrderTraceabilityResponseDto getOrderTraceability(@PathVariable("orderId") long orderId,
                                                            @RequestParam("customerId") long customerId) {
        return handler.getOrderTraceability(orderId, customerId);
    }

    @PostMapping("/events")
    @Operation(
            summary = "Register an order traceability event",
            security = @SecurityRequirement(
                    name = "internalServiceToken"
            )
    )
    @ApiResponse(
            responseCode = "204",
            description = "Event registered or already processed"
    )
    @ApiResponse(
            responseCode = "400",
            description = "Invalid event"
    )
    @ApiResponse(
            responseCode = "401",
            description = "Invalid internal service token"
    )
    @ApiResponse(
            responseCode = "409",
            description = "Event ID conflicts with existing data"
    )
    public ResponseEntity<Void> registerEvent(
            @Valid @RequestBody
            RegisterTraceabilityEventRequestDto request
    ) {

        handler.registerEvent(request);

        return ResponseEntity.noContent().build();
    }
}