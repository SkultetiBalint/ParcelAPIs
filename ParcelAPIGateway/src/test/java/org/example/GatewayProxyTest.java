package org.example;

import org.example.FakeBackend.Reply;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A gateway viselkedése valódi HTTP kapcsolaton keresztül, álbackenddel:
 * útvonal- és fejléc-továbbítás, státusz-átadás, időtúllépés, méretkorlát, CORS.
 */
@SpringBootTest
@AutoConfigureMockMvc
class GatewayProxyTest {

    private static final FakeBackend BACKEND;

    static {
        try {
            BACKEND = new FakeBackend();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @Autowired private MockMvc mockMvc;

    @DynamicPropertySource
    static void gateway(DynamicPropertyRegistry registry) {
        registry.add("gateway.backend-url", BACKEND::url);
        registry.add("gateway.read-timeout", () -> "PT0.5S");
        registry.add("gateway.max-body-size", () -> "1KB");
        registry.add("gateway.allowed-origins", () -> "http://localhost:4200");
    }

    @AfterAll
    static void stopBackend() {
        BACKEND.close();
    }

    @BeforeEach
    void defaultReply() {
        BACKEND.reply(Reply.json(200, "{\"ok\":true}"));
    }

    @Test
    void get_forwardsPathQueryAndAllowedHeaders() throws Exception {
        mockMvc.perform(get("/gateway-api/v1/parcels/5/trackings?sort=desc")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi")
                        .header("X-Request-Id", "req-42")
                        .header(HttpHeaders.COOKIE, "session=should-not-pass"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"ok\":true}"))
                .andExpect(header().string("X-Request-Id", "req-42"));

        FakeBackend.Received received = BACKEND.last();
        assertThat(received.method()).isEqualTo("GET");
        assertThat(received.path()).isEqualTo("/api/v1/parcels/5/trackings");
        assertThat(received.query()).isEqualTo("sort=desc");
        assertThat(received.header("Authorization")).isEqualTo("Bearer abc.def.ghi");
        assertThat(received.header("X-Request-Id")).isEqualTo("req-42");
        assertThat(received.header("X-Forwarded-For")).isNotBlank();
        assertThat(received.header("Cookie")).isNull();
    }

    @Test
    void post_forwardsBodyAndPassesCreatedStatus() throws Exception {
        BACKEND.reply(Reply.json(201, "{\"id\":7}"));

        mockMvc.perform(post("/gateway-api/v1/parcels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcelNumber\":\"PCL-X1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7));

        assertThat(BACKEND.last().method()).isEqualTo("POST");
        assertThat(BACKEND.last().body()).isEqualTo("{\"parcelNumber\":\"PCL-X1\"}");
        assertThat(BACKEND.last().header("Content-Type")).startsWith("application/json");
    }

    @Test
    void patchPutAndDelete_areSupported() throws Exception {
        mockMvc.perform(patch("/gateway-api/v1/parcels/1/pickup").contentType(MediaType.APPLICATION_JSON)
                .content("{\"pickupCode\":\"ABCD2345\"}")).andExpect(status().isOk());
        assertThat(BACKEND.last().method()).isEqualTo("PATCH");

        mockMvc.perform(put("/gateway-api/v1/clients/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        assertThat(BACKEND.last().method()).isEqualTo("PUT");

        BACKEND.reply(new Reply(204, "application/json", "", Map.of(), 0));
        mockMvc.perform(delete("/gateway-api/v1/parcels/1")).andExpect(status().isNoContent());
        assertThat(BACKEND.last().method()).isEqualTo("DELETE");
    }

    @Test
    void backendErrorsArePassedThroughUnchanged() throws Exception {
        String error = "{\"httpStatusCode\":404,\"ownStatusCode\":1003,\"message\":\"A csomag nem található.\"}";
        BACKEND.reply(Reply.json(404, error));

        mockMvc.perform(get("/gateway-api/v1/parcels/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().json(error));
    }

    @Test
    void retryAfterIsPassedThrough_internalHeadersAreNot() throws Exception {
        BACKEND.reply(new Reply(429, "application/json", "{}", Map.of("Retry-After", "30"), 0));

        mockMvc.perform(post("/gateway-api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, "30"))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
                .andExpect(header().doesNotExist(HttpHeaders.SERVER));
    }

    @Test
    void slowBackend_is504() throws Exception {
        BACKEND.reply(new Reply(200, "application/json", "{}", Map.of(), 2_000));

        mockMvc.perform(get("/gateway-api/v1/parcels"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.ownStatusCode").value(9002))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void tooLargeBody_is413_andIsNotForwarded() throws Exception {
        BACKEND.reply(Reply.json(200, "{\"marker\":1}"));
        mockMvc.perform(get("/gateway-api/v1/apms")).andExpect(status().isOk());
        FakeBackend.Received before = BACKEND.last();

        mockMvc.perform(post("/gateway-api/v1/parcels").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"x\":\"" + "a".repeat(2_000) + "\"}"))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.ownStatusCode").value(2010));
        assertThat(BACKEND.last()).isSameAs(before);
    }

    @Test
    void pathsOutsideTheApiAreNotForwarded() throws Exception {
        mockMvc.perform(get("/api/v1/parcels")).andExpect(status().isNotFound());
        mockMvc.perform(get("/gateway-api/parcels")).andExpect(status().isNotFound());
    }

    @Test
    void suspiciousPathsAreRejected() throws Exception {
        // URI.create: a MockMvc ne kódolja újra a már kódolt útvonalat
        mockMvc.perform(get(URI.create("/gateway-api/v1/parcels/%2e%2e/actuator")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(URI.create("/gateway-api/v1/parcels/a%20b"))).andExpect(status().isBadRequest());
    }

    @Test
    void corsPreflight_allowedOriginOnly() throws Exception {
        mockMvc.perform(options("/gateway-api/v1/parcels")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));

        mockMvc.perform(options("/gateway-api/v1/parcels")
                        .header(HttpHeaders.ORIGIN, "https://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void securityHeadersArePresent() throws Exception {
        mockMvc.perform(get("/gateway-api/v1/apms"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().exists("Content-Security-Policy"));
    }

    @Test
    void actuatorLivenessAndReadiness() throws Exception {
        mockMvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
        // az álbackend minden útvonalra 200-at ad, így a readiness is UP
        mockMvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/info")).andExpect(jsonPath("$.app.name").value("ParcelAPI Gateway"));
    }
}
