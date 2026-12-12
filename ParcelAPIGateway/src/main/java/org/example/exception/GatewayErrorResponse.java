package org.example.exception;

import java.time.Instant;

/**
 * Egységes hibaválasz – ugyanaz a szerkezet, mint a ParcelAPI ErrorResponseDTO-ja,
 * így a frontendnek nem kell megkülönböztetnie, melyik réteg adta a hibát.
 */
public record GatewayErrorResponse(
        int httpStatusCode,
        int ownStatusCode,
        String message,
        Instant timestamp,
        String path,
        String requestId) {
}
