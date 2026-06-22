package com.healthcare;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke test: boots the full application context against a real PostgreSQL
 * container, exercising Flyway migrations + Hibernate schema validation + bean
 * wiring. Named *Test so it runs under surefire as the fast feedback gate.
 */
@SpringBootTest
class ContextLoadsTest extends AbstractPostgresTest {

    @Test
    void contextLoads() {
    }
}
