package com.simplecarcost.insights;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/// Real Postgres and Kafka, started once for all tests. The database is set up by the same script as production.
final class Containers {
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16.6-alpine")
            .withEnv("COST_DB_PASSWORD", "test-cost")
            .withEnv("INSIGHTS_DB_PASSWORD", "test-insights")
            .withCopyFileToContainer(MountableFile.forHostPath("../../deploy/postgres/init.sql"), "/init/init.sql")
            .withCopyFileToContainer(MountableFile.forHostPath("../../deploy/postgres/dev-init.sh", 0755), "/docker-entrypoint-initdb.d/init.sh");
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.3.2");

    static {
        POSTGRES.start();
        KAFKA.start();
    }

    static void register(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:postgresql://%s:%d/simplecarcost?currentSchema=insights"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432)));
        registry.add("spring.datasource.username", () -> "scc_insights");
        registry.add("spring.datasource.password", () -> "test-insights");
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    private Containers() {}
}
