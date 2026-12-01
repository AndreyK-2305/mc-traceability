package com.pragma.traceability.infrastructure.out.dynamodb;

import com.pragma.traceability.domain.exception.TraceabilityEventConflictException;
import com.pragma.traceability.domain.model.OrderStatus;
import com.pragma.traceability.domain.model.TraceabilityEvent;
import com.pragma.traceability.domain.spi.ITraceabilityPersistencePort;
import com.pragma.traceability.infrastructure.out.dynamodb.adapter.TraceabilityDynamoDbAdapter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.pragma.traceability.domain.model.OrderStatus.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"internal.traceability-service-token=test-traceability-token",
        "aws.dynamodb.table-name=hu18_test"})
@AutoConfigureMockMvc
@Testcontainers
class TraceabilityDynamoDbIntegrationTest {
    private static final String TABLE = "hu18_test";
    private static final String TOKEN = "test-traceability-token";
    private static final String EFFICIENCY = "/internal/traceability/restaurants/{id}/efficiency";
    private static final String HISTORY = "/internal/traceability/orders/{id}";

    @Container
    static final GenericContainer<?> DYNAMODB = new GenericContainer<>(
            DockerImageName.parse("amazon/dynamodb-local:latest"))
            .withExposedPorts(8000)
            .withCommand("-jar", "DynamoDBLocal.jar", "-inMemory", "-sharedDb");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("aws.dynamodb.endpoint", () -> "http://" + DYNAMODB.getHost()
                + ":" + DYNAMODB.getMappedPort(8000));
    }

    @Autowired
    private ITraceabilityPersistencePort persistence;

    @Autowired
    private DynamoDbClient dynamoDbClient;

    @Autowired
    private MockMvc mvc;

    @BeforeAll
    static void createTable(@Autowired DynamoDbClient client) {
        assertThat(client.listTables().tableNames()).isEmpty();
        client.createTable(CreateTableRequest.builder().tableName(TABLE)
                .billingMode(BillingMode.PAY_PER_REQUEST)
                .attributeDefinitions(attribute("orderId", ScalarAttributeType.N),
                        attribute("eventId", ScalarAttributeType.S), attribute("restaurantId", ScalarAttributeType.N))
                .keySchema(key("orderId", KeyType.HASH), key("eventId", KeyType.RANGE))
                .globalSecondaryIndexes(GlobalSecondaryIndex.builder()
                        .indexName(TraceabilityDynamoDbAdapter.RESTAURANT_INDEX)
                        .keySchema(key("restaurantId", KeyType.HASH))
                        .projection(Projection.builder().projectionType(ProjectionType.ALL).build())
                        .build())
                .build());
    }

    @Test
    void shouldConnectToDynamoDb() {
        assertThat(dynamoDbClient.listTables().tableNames()).containsExactly(TABLE);
    }

    @Test
    void queriesEveryIndexPageAndPreservesOrderLookupAndIdempotency() {
        // Seven items exceed DynamoDB's one-megabyte Query page.
        String payload = "x".repeat(190_000);
        var first = event(100, 91, 0, PENDING, null, payload);
        persistence.saveEvent(first);
        persistence.saveEvent(first);
        for (int i = 1; i <= 6; i++) {
            persistence.saveEvent(event(100 + i, 91, 0, PENDING, null, payload));
        }
        persistence.saveEvent(event(200, 92, 0, PENDING, null, "customer@local.test"));

        var conflicting = new TraceabilityEvent(first.eventId(), first.orderId(), first.customerId(),
                "different@local.test", first.restaurantId(), first.occurredAt(), null, PENDING, null, null);
        assertThatThrownBy(() -> persistence.saveEvent(conflicting)).isInstanceOf(TraceabilityEventConflictException.class);
        var firstPage = dynamoDbClient.query(QueryRequest.builder().tableName(TABLE)
                .indexName(TraceabilityDynamoDbAdapter.RESTAURANT_INDEX)
                .keyConditionExpression("restaurantId = :restaurant")
                .expressionAttributeValues(java.util.Map.of(":restaurant", AttributeValue.fromN("91")))
                .build());
        assertThat(firstPage.lastEvaluatedKey()).isNotEmpty();
        assertThat(persistence.findByOrderId(100L)).containsExactly(first);
        assertThat(persistence.findByRestaurantId(91)).hasSize(7).contains(first)
                .allMatch(event -> event.restaurantId() == 91);
        assertThat(persistence.findByRestaurantId(92)).hasSize(1);
    }

    @Test
    void demandsTokenAndSupportsEmptyAndInvalidRestaurant() throws Exception {
        mvc.perform(get(EFFICIENCY, 93)).andExpect(status().isUnauthorized());
        mvc.perform(get(EFFICIENCY, 93).header("X-Service-Token", "wrong")).andExpect(status().isUnauthorized());
        mvc.perform(get(EFFICIENCY, 0).header("X-Service-Token", TOKEN)).andExpect(status().isBadRequest());
        mvc.perform(get(EFFICIENCY, 93).header("X-Service-Token", TOKEN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.orders").isEmpty())
                .andExpect(jsonPath("$.employees").isEmpty()).andExpect(jsonPath("$.totalDeliveredOrders").value(0));
    }

    @Test
    void calculatesEfficiencyAndRestrictsHistoryToCustomer() throws Exception {
        delivered(300, 6L, 100, 40);
        delivered(301, 7L, 200, 80);
        persistence.saveEvent(event(302, 94, 0, PENDING, null, "customer@local.test"));
        persistence.saveEvent(event(303, 94, 5, CANCELLED, null, "customer@local.test"));
        mvc.perform(get(EFFICIENCY, 94).header("X-Service-Token", TOKEN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalDeliveredOrders").value(2))
                .andExpect(jsonPath("$.averageOrderDurationSeconds").value(150))
                .andExpect(jsonPath("$.orders[0].totalDurationSeconds").value(100))
                .andExpect(jsonPath("$.orders[1].totalDurationSeconds").value(200))
                .andExpect(jsonPath("$.orders[2].status").value("PENDING"))
                .andExpect(jsonPath("$.orders[3].status").value("CANCELLED"))
                .andExpect(jsonPath("$.employees[0].averagePreparationDurationSeconds").value(40))
                .andExpect(jsonPath("$.employees[1].averageOrderDurationSeconds").value(200));
        mvc.perform(get(HISTORY, 300).param("customerId", "4")).andExpect(status().isUnauthorized());
        mvc.perform(get(HISTORY, 300).param("customerId", "4").header("X-Service-Token", "wrong"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(HISTORY, 300).param("customerId", "4").header("X-Service-Token", TOKEN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.transitions.length()").value(4))
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.customerEmail").doesNotExist());
        mvc.perform(get(HISTORY, 300).param("customerId", "5").header("X-Service-Token", TOKEN))
                .andExpect(status().isNotFound());
    }

    private void delivered(long order, long employee, long total, long prep) {
        List<OrderStatus> statuses = List.of(PENDING, IN_PREPARATION, READY, DELIVERED);
        long[] seconds = {0, 10, 10 + prep, total};
        for (int index = statuses.size() - 1; index >= 0; index--) {
            persistence.saveEvent(event(order, 94, seconds[index], statuses.get(index),
                    index == 0 ? null : employee, "customer@local.test"));
        }
    }

    private static TraceabilityEvent event(long order, long restaurant, long seconds, OrderStatus status,
                                           Long employee, String customerEmail) {
        OrderStatus previous = switch (status) {
            case PENDING -> null;
            case IN_PREPARATION, CANCELLED -> PENDING;
            case READY -> IN_PREPARATION;
            case DELIVERED -> READY;
        };
        return new TraceabilityEvent(UUID.randomUUID(), order, 4L, customerEmail, restaurant,
                Instant.EPOCH.plusSeconds(seconds), previous, status,
                employee, employee == null ? null : "employee@local.test");
    }

    private static AttributeDefinition attribute(String name, ScalarAttributeType type) {
        return AttributeDefinition.builder().attributeName(name).attributeType(type).build();
    }

    private static KeySchemaElement key(String name, KeyType type) {
        return KeySchemaElement.builder().attributeName(name).keyType(type).build();
    }
}
