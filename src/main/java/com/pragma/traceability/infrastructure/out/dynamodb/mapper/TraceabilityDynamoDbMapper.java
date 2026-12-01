package com.pragma.traceability.infrastructure.out.dynamodb.mapper;

import com.pragma.traceability.domain.model.OrderStatus;
import com.pragma.traceability.domain.model.TraceabilityEvent;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class TraceabilityDynamoDbMapper {

    public static final String ORDER_ID = "orderId";
    public static final String EVENT_ID = "eventId";

    public Map<String, AttributeValue> toItem(
            TraceabilityEvent event
    ) {

        Map<String, AttributeValue> item = new HashMap<>();

        item.put(EVENT_ID, string(event.eventId().toString()));
        item.put(ORDER_ID, number(event.orderId()));
        item.put("customerId", number(event.customerId()));
        item.put("customerEmail", string(event.customerEmail()));
        item.put("restaurantId", number(event.restaurantId()));
        item.put("occurredAt", string(event.occurredAt().toString()));
        item.put("newStatus", string(event.newStatus().name()));

        if (event.previousStatus() != null) {
            item.put(
                    "previousStatus",
                    string(event.previousStatus().name())
            );
        }

        if (event.employeeId() != null) {
            item.put("employeeId", number(event.employeeId()));
            item.put("employeeEmail", string(event.employeeEmail()));
        }

        return item;
    }

    public TraceabilityEvent toDomain(
            Map<String, AttributeValue> item
    ) {

        return new TraceabilityEvent(
                UUID.fromString(item.get(EVENT_ID).s()),
                Long.valueOf(item.get(ORDER_ID).n()),
                Long.valueOf(item.get("customerId").n()),
                item.get("customerEmail").s(),
                Long.valueOf(item.get("restaurantId").n()),
                Instant.parse(item.get("occurredAt").s()),

                item.containsKey("previousStatus")
                        ? OrderStatus.valueOf(
                        item.get("previousStatus").s()
                )
                        : null,

                OrderStatus.valueOf(item.get("newStatus").s()),

                item.containsKey("employeeId")
                        ? Long.valueOf(item.get("employeeId").n())
                        : null,

                item.containsKey("employeeEmail")
                        ? item.get("employeeEmail").s()
                        : null
        );
    }

    private AttributeValue string(String value) {

        return AttributeValue.builder()
                .s(value)
                .build();
    }

    private AttributeValue number(Long value) {

        return AttributeValue.builder()
                .n(value.toString())
                .build();
    }
}