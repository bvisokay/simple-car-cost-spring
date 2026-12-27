package com.simplecarcost.cost;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class CostApiTest {
    private static final String JEEP = """
            {"description":"2020 Jeep Wrangler","price":20000,"miles":50000,"link":"example.com/jeep"}""";

    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;

    @DynamicPropertySource
    static void containers(DynamicPropertyRegistry registry) {
        Containers.register(registry);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.with(csrf()).contentType("application/json").content(body);
    }

    private static String newName() {
        return "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private void register(String username) throws Exception {
        mvc.perform(json(post("/api/v1/users"), """
                {"username":"%s","email":"%s@example.com","password":"password1"}""".formatted(username, username)))
                .andExpect(status().isCreated());
    }

    private Cookie login(String username, String password) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/login"), """
                {"username":"%s","password":"%s"}""".formatted(username, password)))
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie("scc_token");
    }

    private Cookie newUser() throws Exception {
        var name = newName();
        register(name);
        return login(name, "password1");
    }

    private String addJeep(Cookie user) throws Exception {
        var body = mvc.perform(json(post("/api/v1/cars"), JEEP).cookie(user))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void registrationNormalizesAndRejectsDuplicates() throws Exception {
        var name = newName();
        mvc.perform(json(post("/api/v1/users"), """
                {"username":" %s ","email":"%s@Example.com","password":"password1"}""".formatted(name.toUpperCase(), name)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.username").value(name));
        mvc.perform(json(post("/api/v1/users"), """
                {"username":"%s","email":"other%s@example.com","password":"password1"}""".formatted(name, name)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errors[0].field").value("username"));
        mvc.perform(json(post("/api/v1/users"), """
                {"username":"%s","email":"%s@example.com","password":"password1"}""".formatted(newName(), name)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errors[0].field").value("email"));
        mvc.perform(get("/api/v1/users/availability").param("username", name.toUpperCase()))
                .andExpect(jsonPath("$.available").value(false));
        mvc.perform(get("/api/v1/users/availability").param("email", newName() + "@example.com"))
                .andExpect(jsonPath("$.available").value(true));
        mvc.perform(get("/api/v1/users/availability").param("password", "x")).andExpect(status().isBadRequest());
    }

    @Test
    void validationErrorsAreProblemDetailsNamingEachField() throws Exception {
        mvc.perform(json(post("/api/v1/users"), """
                {"username":"a!","email":"nope","password":"short"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.errors[*].field").value(org.hamcrest.Matchers.hasItems("username", "email", "password")));
        // 50 characters, but more than the 72 bytes bcrypt can use
        mvc.perform(json(post("/api/v1/users"), """
                {"username":"%s","email":"%s@example.com","password":"%s"}""".formatted(newName(), newName(), "é".repeat(50))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("password"));
    }

    @Test
    void signInCookieIsProtectedAndLastsOneDay() throws Exception {
        var name = newName();
        register(name);
        mvc.perform(json(post("/api/v1/auth/login"), """
                {"username":"%s","password":"password1"}""".formatted(name.toUpperCase())))
                .andExpect(cookie().httpOnly("scc_token", true))
                .andExpect(cookie().attribute("scc_token", "SameSite", "Lax"))
                .andExpect(cookie().maxAge("scc_token", 86_400));
        mvc.perform(json(post("/api/v1/auth/login"), """
                {"username":"%s","password":"wrongpass"}""".formatted(name)))
                .andExpect(status().isUnauthorized()).andExpect(cookie().doesNotExist("scc_token"));
        mvc.perform(json(post("/api/v1/auth/login"), """
                {"username":"nobodyhere","password":"password1"}""")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/logout").with(csrf())).andExpect(cookie().maxAge("scc_token", 0));
    }

    @Test
    void protectsPrivateEndpoints() throws Exception {
        mvc.perform(get("/api/v1/cars")).andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        mvc.perform(get("/api/v1/users/me").cookie(new Cookie("scc_token", "forged"))).andExpect(status().isUnauthorized());
        // Signed in, but without a CSRF token
        mvc.perform(post("/api/v1/cars").cookie(newUser()).contentType("application/json").content(JEEP))
                .andExpect(status().isForbidden());
    }

    @Test
    void publishesOnlyThePublicKey() throws Exception {
        mvc.perform(get("/.well-known/jwks.json"))
                .andExpect(jsonPath("$.keys[0].n").exists()).andExpect(jsonPath("$.keys[0].d").doesNotExist());
    }

    @Test
    void addsListsEditsAndDeletesCars() throws Exception {
        var user = newUser();
        mvc.perform(get("/api/v1/cars").cookie(user)).andExpect(status().isOk()).andExpect(content().json("[]"));

        var id = addJeep(user);
        mvc.perform(get("/api/v1/cars").cookie(user))
                .andExpect(jsonPath("$[0].link").value("https://example.com/jeep"))
                .andExpect(jsonPath("$[0].remainingMonths").value(80))
                .andExpect(jsonPath("$[0].costPerRemainingMonth").value(250.0))
                .andExpect(jsonPath("$[0].createdAt").exists());

        mvc.perform(json(put("/api/v1/cars/" + id), """
                {"description":"Edited","price":10000,"miles":50000}""").cookie(user))
                .andExpect(status().isOk()).andExpect(jsonPath("$.price").value(10000)).andExpect(jsonPath("$.link").isEmpty());
        // The old app skipped validation on edit
        mvc.perform(json(put("/api/v1/cars/" + id), """
                {"description":"Edited","price":-5,"miles":50000}""").cookie(user))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("price"));

        mvc.perform(delete("/api/v1/cars/" + id).with(csrf()).cookie(user)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/cars/" + id).cookie(user)).andExpect(status().isNotFound());
    }

    @Test
    void anotherUsersCarLooksMissing() throws Exception {
        var id = addJeep(newUser());
        var other = newUser();
        mvc.perform(get("/api/v1/cars/" + id).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(json(put("/api/v1/cars/" + id), JEEP).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/cars/" + id).with(csrf()).cookie(other)).andExpect(status().isNotFound());
        assertThat(db.sql("SELECT count(*) FROM cars WHERE id = ?::uuid").param(id).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void rejectsNumbersThatAreNotWhole() throws Exception {
        for (var price : List.of("\"abc\"", "12.5", "99999999999")) {
            mvc.perform(json(post("/api/v1/estimates"), """
                    {"description":"Jeep","price":%s,"miles":1}""".formatted(price)))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("price"));
        }
        mvc.perform(json(post("/api/v1/estimates"), "{oops")).andExpect(status().isBadRequest());
    }

    @Test
    void estimatesWithoutSigningIn() throws Exception {
        mvc.perform(json(post("/api/v1/estimates"), JEEP))
                .andExpect(status().isOk()).andExpect(jsonPath("$.costPerRemainingMonth").value(250.0));
    }

    @Test
    void importsALine() throws Exception {
        var user = newUser();
        mvc.perform(json(post("/api/v1/cars/import"), """
                {"line":"Honda Fit, 9000, 60000, https://example.com/a,b"}""").cookie(user))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.miles").value(60000)).andExpect(jsonPath("$.link").value("https://example.com/a,b"));
        mvc.perform(json(post("/api/v1/cars/import"), "{\"line\":\"Honda Fit, 9000, 60000\"}").cookie(user))
                .andExpect(status().isCreated());
        mvc.perform(json(post("/api/v1/cars/import"), "{\"line\":\"Honda Fit, 9000\"}").cookie(user))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/v1/cars/import"), "{\"line\":\"Honda Fit, 9000, lots\"}").cookie(user))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("miles"));
        mvc.perform(json(post("/api/v1/cars/import"), "{\"line\":\"Honda Fit, 0, 60000\"}").cookie(user))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("price"));
    }

    @Test
    void settingsChangeEveryEstimate() throws Exception {
        var user = newUser();
        addJeep(user);
        mvc.perform(json(put("/api/v1/users/me/settings"), "{\"annualMiles\":12000,\"usefulMiles\":100000}").cookie(user))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/cars").cookie(user)).andExpect(jsonPath("$[0].remainingMonths").value(50));
        mvc.perform(json(put("/api/v1/users/me/settings"), "{\"annualMiles\":1,\"usefulMiles\":100000}").cookie(user))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("annualMiles"));
    }

    @Test
    void changesPassword() throws Exception {
        var name = newName();
        register(name);
        var user = login(name, "password1");
        mvc.perform(json(put("/api/v1/users/me/password"), "{\"oldPassword\":\"wrong\",\"newPassword\":\"password2\"}").cookie(user))
                .andExpect(status().isForbidden());
        mvc.perform(json(put("/api/v1/users/me/password"), "{\"oldPassword\":\"password1\",\"newPassword\":\"short\"}").cookie(user))
                .andExpect(status().isBadRequest());
        mvc.perform(json(put("/api/v1/users/me/password"), "{\"oldPassword\":\"password1\",\"newPassword\":\"password2\"}").cookie(user))
                .andExpect(status().isNoContent());
        login(name, "password2");
    }

    @Test
    void sendsActivityToKafka() throws Exception {
        var config = Map.<String, Object>of("bootstrap.servers", Containers.KAFKA.getBootstrapServers(),
                "group.id", UUID.randomUUID().toString(), "auto.offset.reset", "earliest");
        try (var consumer = new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of("activity.v1"));
            var user = newUser();
            var description = "Kafka car " + newName();
            mvc.perform(json(post("/api/v1/cars"), """
                    {"description":"%s","price":1,"miles":1}""".formatted(description)).cookie(user)).andExpect(status().isCreated());

            var deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
            while (System.nanoTime() < deadline) {
                for (var message : consumer.poll(Duration.ofMillis(500))) {
                    if (description.equals(JsonPath.read(message.value(), "$.detail"))) {
                        assertThat(JsonPath.<Map<String, Object>>read(message.value(), "$"))
                                .containsOnlyKeys("id", "userId", "type", "detail", "occurredAt")
                                .containsEntry("type", "CAR_ADDED");
                        // Contract: ISO-8601 text, which insights-service parses
                        assertThat(JsonPath.<Object>read(message.value(), "$.occurredAt")).asString().startsWith("20");
                        return;
                    }
                }
            }
            throw new AssertionError("No CAR_ADDED message arrived");
        }
    }
}
