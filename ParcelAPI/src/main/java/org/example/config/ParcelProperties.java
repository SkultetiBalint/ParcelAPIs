package org.example.config;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Csomag-életciklus beállítások: átvételi ablak hossza.
 */
@Validated
@ConfigurationProperties(prefix = "app.parcel")
public record ParcelProperties(@NotNull Duration pickupWindow, long expiryCheckIntervalMs) {
}
