package com.simplecarcost.cost;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/// The app must not depend on Kafka: nothing listens on the configured port here.
@SpringBootTest
@AutoConfigureMockMvc
class KafkaDownTest {
    @Autowired MockMvc mvc;

    @DynamicPropertySource
    static void containers(DynamicPropertyRegistry registry) {
        Containers.register(registry);
        registry.add("spring.kafka.bootstrap-servers", () -> "localhost:1");
    }

    @Test
    void requestsStillSucceedQuickly() throws Exception {
        var name = "k" + UUID.randomUUID().toString().substring(0, 8);
        var start = System.nanoTime();
        mvc.perform(post("/api/v1/users").with(csrf()).contentType("application/json").content("""
                {"username":"%s","email":"%s@example.com","password":"password1"}""".formatted(name, name)))
                .andExpect(status().isCreated());
        // Below the producer's own 2 second wait, so the request did not wait for Kafka
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(2));
    }
}
