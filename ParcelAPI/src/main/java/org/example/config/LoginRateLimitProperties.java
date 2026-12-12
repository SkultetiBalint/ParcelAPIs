package org.example.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Bejelentkezési kísérletek korlátja IP-címenként egy időablakon belül.
 */
@Validated
@ConfigurationProperties(prefix = "security.login-rate-limit")
public record LoginRateLimitProperties(@Min(1) int maxAttempts, @NotNull Duration window) {
}
