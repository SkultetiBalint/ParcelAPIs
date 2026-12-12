package org.example.security;

import java.time.Instant;

/** A kiadott JWT és a lejárata. */
public record IssuedToken(String token, Instant expiresAt) {
}
