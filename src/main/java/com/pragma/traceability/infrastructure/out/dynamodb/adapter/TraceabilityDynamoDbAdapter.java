package com.pragma.traceability.infrastructure.out.dynamodb.adapter;

import com.pragma.traceability.domain.exception.TraceabilityEventConflictException;
import com.pragma.traceability.domain.model.TraceabilityEvent;
import com.pragma.traceability.domain.spi.ITraceabilityPersistencePort;
import com.pragma.traceability.infrastructure.out.dynamodb.mapper.TraceabilityDynamoDbMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

import java.util.List;
import java.util.Map;

import static com.pragma.traceability.infrastructure.out.dynamodb.mapper.TraceabilityDynamoDbMapper.EVENT_ID;
import static com.pragma.traceability.infrastructure.out.dynamodb.mapper.TraceabilityDynamoDbMapper.ORDER_ID;

@Repository
public class TraceabilityDynamoDbAdapter
        implements ITraceabilityPersistencePort {

    public static final String RESTAURANT_INDEX = "restaurantId-index";

    private final DynamoDbClient dynamoDbClient;

    private final TraceabilityDynamoDbMapper mapper;

    private final String tableName;

    public TraceabilityDynamoDbAdapter(
            DynamoDbClient dynamoDbClient,
            TraceabilityDynamoDbMapper mapper,
            @Value("${aws.dynamodb.table-name}") String tableName
    ) {

        this.dynamoDbClient = dynamoDbClient;
        this.mapper = mapper;
        this.tableName = tableName;
    }

    @Override
    public void saveEvent(TraceabilityEvent event) {

        Map<String, AttributeValue> item = mapper.toItem(event);

        PutItemRequest request = PutItemRequest.builder()
                .tableName(tableName)
                .item(item)
                .conditionExpression(
                        "attribute_not_exists(#pk)"
                )
                .expressionAttributeNames(
                        Map.of("#pk", ORDER_ID)
                )
                .build();

        try {

            dynamoDbClient.putItem(request);

        } catch (ConditionalCheckFailedException exception) {

            verifyExistingEvent(event, item);
        }
    }

    @Override
    public List<TraceabilityEvent> findByOrderId(Long orderId) {

        QueryRequest request = QueryRequest.builder()
                .tableName(tableName)
                .keyConditionExpression("#pk = :orderId")
                .expressionAttributeNames(
                        Map.of("#pk", ORDER_ID)
                )
                .expressionAttributeValues(
                        Map.of(
                                ":orderId",
                                AttributeValue.builder()
                                        .n(orderId.toString())
                                        .build()
                        )
                )
                .consistentRead(true)
                .build();

        return query(request);
    }

    @Override
    public List<TraceabilityEvent> findByRestaurantId(long restaurantId) {
        QueryRequest request = QueryRequest.builder()
                .tableName(tableName)
                .indexName(RESTAURANT_INDEX)
                .keyConditionExpression("restaurantId = :restaurant")
                .expressionAttributeValues(Map.of(":restaurant",
                        AttributeValue.builder().n(Long.toString(restaurantId)).build()))
                .build();
        return query(request);
    }

    private List<TraceabilityEvent> query(QueryRequest request) {
        return dynamoDbClient.queryPaginator(request).items().stream().map(mapper::toDomain).toList();
    }

    private void verifyExistingEvent(
            TraceabilityEvent event,
            Map<String, AttributeValue> item
    ) {

        GetItemRequest request = GetItemRequest.builder()
                .tableName(tableName)
                .key(
                        Map.of(
                                ORDER_ID, item.get(ORDER_ID),
                                EVENT_ID, item.get(EVENT_ID)
                        )
                )
                .consistentRead(true)
                .build();

        Map<String, AttributeValue> existing =
                dynamoDbClient.getItem(request).item();

        if (existing.isEmpty()
                || !event.equals(mapper.toDomain(existing))) {

            throw new TraceabilityEventConflictException();
        }
    }
}