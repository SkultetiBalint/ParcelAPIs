package org.example;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Elérhetetlen backend: 502, egységes hibaválasz, belső részlet nélkül; readiness DOWN. */
@SpringBootTest
@AutoConfigureMockMvc
class GatewayBackendDownTest {

    @Autowired private MockMvc mockMvc;

    @DynamicPropertySource
    static void gateway(DynamicPropertyRegistry registry) {
        registry.add("gateway.backend-url", () -> "http://127.0.0.1:" + freePort());
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @Test
    void unreachableBackend_is502WithoutInternals() throws Exception {
        mockMvc.perform(get("/gateway-api/v1/parcels").header("X-Request-Id", "down-1"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.httpStatusCode").value(502))
                .andExpect(jsonPath("$.ownStatusCode").value(9001))
                .andExpect(jsonPath("$.requestId").value("down-1"))
                .andExpect(jsonPath("$.path").value("/gateway-api/v1/parcels"))
                .andExpect(content().string(not(containsString("127.0.0.1"))))
                .andExpect(content().string(not(containsString("Connection refused"))));
    }

    @Test
    void readinessIsDown_livenessIsUp() throws Exception {
        mockMvc.perform(get("/actuator/health/readiness")).andExpect(status().isServiceUnavailable());
        mockMvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    }
}
