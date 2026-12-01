package com.pragma.traceability.infrastructure.out.dynamodb;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "internal.traceability-service-token=test-traceability-token"
})@Testcontainers
class TraceabilityDynamoDbIntegrationTest {

    @Container
    static final GenericContainer<?> DYNAMODB =
            new GenericContainer<>(
                    DockerImageName.parse(
                            "amazon/dynamodb-local:latest"
                    )
            )
                    .withExposedPorts(8000)
                    .withCommand(
                            "-jar",
                            "DynamoDBLocal.jar",
                            "-inMemory",
                            "-sharedDb"
                    );

    @DynamicPropertySource
    static void configureProperties(
            DynamicPropertyRegistry registry
    ) {

        registry.add(
                "aws.dynamodb.endpoint",
                () -> "http://" + DYNAMODB.getHost()
                        + ":" + DYNAMODB.getMappedPort(8000)
        );
    }

    @Autowired
    private DynamoDbClient dynamoDbClient;

    @Test
    void shouldConnectToDynamoDb() {

        assertTrue(
                dynamoDbClient.listTables()
                        .tableNames()
                        .isEmpty()
        );
    }
}