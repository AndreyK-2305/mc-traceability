package com.pragma.traceability;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "internal.traceability-service-token=test-traceability-token"
})
class TraceabilityApplicationTests {

    @Test
    void contextLoads() {
    }
}