package com.nexusgrid.inventory;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class InventoryServiceContextTest {

    @Test
    void contextLoads() {
        // passes if the Spring context (JPA, Kafka beans, security disabled) loads
    }
}
