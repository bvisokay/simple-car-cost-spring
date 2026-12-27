package com.simplecarcost.insights;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class InsightsApiTest {
    private static RSAKey key;
    private static HttpServer costService;

    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired KafkaTemplate<String, String> kafka;

    @DynamicPropertySource
    static void setup(DynamicPropertyRegistry registry) throws Exception {
        Containers.register(registry);
        // Stands in for cost-service, which publishes the key that signs cookies
        key = new RSAKeyGenerator(2048).keyID("test").algorithm(JWSAlgorithm.RS256).generate();
        var body = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        costService = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        costService.createContext("/jwks", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        costService.start();
        registry.add("app.jwt-jwks-url", () -> "http://localhost:" + costService.getAddress().getPort() + "/jwks");
    }

    @AfterAll
    static void stop() {
        costService.stop(0);
    }

    private static Cookie cookie(RSAKey signingKey, UUID user, String issuer, Instant expires) throws Exception {
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(),
                new JWTClaimsSet.Builder().subject(user.toString()).issuer(issuer).expirationTime(Date.from(expires)).build());
        jwt.sign(new RSASSASigner(signingKey));
        return new Cookie("scc_token", jwt.serialize());
    }

    private static Cookie cookie(UUID user) throws Exception {
        return cookie(key, user, "simple-car-cost", Instant.now().plusSeconds(600));
    }

    private static String event(UUID id, UUID user, String type, String detail) {
        return """
                {"id":"%s","userId":"%s","type":"%s","detail":"%s","occurredAt":"%s","addedLater":true}"""
                .formatted(id, user, type, detail, Instant.now());
    }

    private void awaitRows(UUID user, long expected) throws InterruptedException {
        var deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        long rows = -1;
        while (System.nanoTime() < deadline) {
            rows = db.sql("SELECT count(*) FROM activity WHERE user_id = ?").param(user).query(Long.class).single();
            if (rows == expected) return;
            Thread.sleep(100);
        }
        assertThat(rows).isEqualTo(expected);
    }

    @Test
    void storesEachEventOnceAndSurvivesBadMessages() throws Exception {
        var user = UUID.randomUUID();
        var repeated = event(UUID.randomUUID(), user, "CAR_ADDED", "Jeep");
        kafka.send("activity.v1", "not json").get();
        kafka.send("activity.v1", "{}").get();
        kafka.send("activity.v1", user.toString(), repeated).get();
        kafka.send("activity.v1", user.toString(), repeated).get();
        // Same key, so it arrives after both copies: once it is stored, the duplicate has been handled
        kafka.send("activity.v1", user.toString(), event(UUID.randomUUID(), user, "CAR_REMOVED", "Jeep")).get();

        awaitRows(user, 2);
        mvc.perform(get("/api/v1/insights/activity").cookie(cookie(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.recent.length()").value(2))
                .andExpect(jsonPath("$.recent[0].type").value("CAR_REMOVED"))
                .andExpect(jsonPath("$.counts[0].type").value("CAR_ADDED"))
                .andExpect(jsonPath("$.counts[0].count").value(1));
        mvc.perform(get("/api/v1/insights/activity").param("limit", "1").cookie(cookie(user)))
                .andExpect(jsonPath("$.recent.length()").value(1));
        mvc.perform(get("/api/v1/insights/activity").cookie(cookie(UUID.randomUUID())))
                .andExpect(jsonPath("$.recent.length()").value(0));
    }

    @Test
    void rejectsMissingExpiredAndForgedCookies() throws Exception {
        var user = UUID.randomUUID();
        var later = Instant.now().plusSeconds(600);
        mvc.perform(get("/api/v1/insights/activity")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/insights/activity")
                .cookie(cookie(key, user, "simple-car-cost", Instant.now().minusSeconds(600)))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/insights/activity")
                .cookie(cookie(key, user, "someone-else", later))).andExpect(status().isUnauthorized());
        var otherKey = new RSAKeyGenerator(2048).keyID("test").generate();
        mvc.perform(get("/api/v1/insights/activity")
                .cookie(cookie(otherKey, user, "simple-car-cost", later))).andExpect(status().isUnauthorized());
    }

    @Test
    void cannotReadTheOtherServicesSchema() {
        assertThat(db.sql("SELECT has_schema_privilege('scc_insights', 'cost', 'USAGE')").query(Boolean.class).single()).isFalse();
    }
}
