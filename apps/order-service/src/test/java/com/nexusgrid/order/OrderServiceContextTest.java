package com.nexusgrid.order;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifies the Spring application context loads successfully.
 * Uses H2 in-memory database (flyway disabled) and no real Kafka/Redis.
 */
@SpringBootTest
@ActiveProfiles("test")
class OrderServiceContextTest {

    @Test
    void contextLoads() {
        // passes if context loads without exceptions
    }
}
