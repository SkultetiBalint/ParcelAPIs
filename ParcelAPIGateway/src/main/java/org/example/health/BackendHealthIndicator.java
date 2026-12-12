package org.example.health;

import lombok.RequiredArgsConstructor;
import org.example.config.GatewayProperties;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;

/**
 * A gateway csak akkor „kész” (readiness), ha a ParcelAPI is kész. Élő (liveness)
 * állapotát ez nem befolyásolja, így a backend kiesése miatt nem indul újra a gateway.
 */
@Component("backend")
@RequiredArgsConstructor
public class BackendHealthIndicator implements HealthIndicator {

    private final RestClient backendRestClient;
    private final GatewayProperties properties;

    @Override
    public Health health() {
        try {
            backendRestClient.get()
                    .uri(URI.create(properties.backendUrl() + "/actuator/health/readiness"))
                    .retrieve()
                    .toBodilessEntity();
            return Health.up().build();
        } catch (RuntimeException ex) {
            return Health.down().build();
        }
    }
}
