package org.example.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

/**
 * A gateway beállításai (környezeti változókból, lásd application.properties).
 *
 * @param backendUrl     a ParcelAPI alap URL-je (pl. http://parcel-api:8081)
 * @param connectTimeout kapcsolódási időkorlát a backend felé
 * @param readTimeout    válasz-időkorlát a backend felé (túllépésnél 504)
 * @param maxBodySize    a továbbítható kéréstörzs legnagyobb mérete (túllépésnél 413)
 * @param allowedOrigins CORS: engedélyezett böngésző-originek (üres lista = nincs cross-origin)
 */
@Validated
@ConfigurationProperties(prefix = "gateway")
public record GatewayProperties(
        @NotBlank String backendUrl,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout,
        @NotNull DataSize maxBodySize,
        List<String> allowedOrigins) {

    public List<String> allowedOriginsOrEmpty() {
        return allowedOrigins == null ? List.of() : allowedOrigins.stream().filter(o -> !o.isBlank()).toList();
    }
}
