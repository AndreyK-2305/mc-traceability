package com.pragma.traceability.infrastructure.input.rest;

import com.pragma.traceability.application.dto.request.RegisterTraceabilityEventRequestDto;
import com.pragma.traceability.application.handler.ITraceabilityHandler;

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
        description = "Internal order event ingestion"
)
public class InternalTraceabilityRestController {

    private final ITraceabilityHandler handler;

    public InternalTraceabilityRestController(
            ITraceabilityHandler handler
    ) {

        this.handler = handler;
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