package org.example.it;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Üzemeltetési végpontok: health, info, metrikák, kérés-azonosító.
 * Az {@code @AutoConfigureObservability} kell ahhoz, hogy a tesztben is legyen Prometheus registry.
 */
@AutoConfigureObservability(tracing = false)
class ActuatorIT extends AbstractIntegrationTest {

    @Test
    void healthIsUp_withoutInternalDetails() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(content().string(not(containsString("jdbc"))));
        mockMvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    }

    @Test
    void infoShowsApplicationVersion() throws Exception {
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app.name").value("ParcelAPI"))
                .andExpect(jsonPath("$.app.version").isNotEmpty());
    }

    @Test
    void prometheusMetricsAreExposed() throws Exception {
        mockMvc.perform(get("/api/v1/public/stats/active-apm-count")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("http_server_requests")));
    }

    @Test
    void otherActuatorEndpointsAreNotExposed() throws Exception {
        mockMvc.perform(get("/actuator/env")).andExpect(status().is4xxClientError());
        mockMvc.perform(get("/actuator/beans")).andExpect(status().is4xxClientError());
    }

    @Test
    void requestIdIsEchoed() throws Exception {
        mockMvc.perform(get("/api/v1/public/stats/active-apm-count").header("X-Request-Id", "it-trace-1"))
                .andExpect(header().string("X-Request-Id", "it-trace-1"));
        mockMvc.perform(get("/api/v1/public/stats/active-apm-count"))
                .andExpect(header().exists("X-Request-Id"));
    }
}
