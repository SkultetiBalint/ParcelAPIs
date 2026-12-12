package org.example.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * JWT beállítások. A titok hiánya vagy rövidsége indításkor hibát okoz (fail fast).
 */
@Validated
@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(
        @NotBlank(message = "A SECURITY_JWT_SECRET környezeti változó megadása kötelező") String secret,
        @NotNull Duration expiration) {
}
