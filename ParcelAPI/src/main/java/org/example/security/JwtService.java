package org.example.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.example.config.JwtProperties;
import org.example.models.enums.UserRoleEnum;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * JWT kiadása és ellenőrzése (HMAC-SHA256). A token a felhasználónevet (sub)
 * és a szerepkört (role) tartalmazza; a jogosultság-ellenőrzés viszont minden
 * kérésnél az adatbázisban tárolt aktuális szerepkör alapján történik.
 */
@Component
public class JwtService {

    static final String ROLE_CLAIM = "role";
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey secretKey;
    private final Duration expiration;
    private final Clock clock;

    public JwtService(JwtProperties properties, Clock clock) {
        byte[] secretBytes = properties.secret().getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "A SECURITY_JWT_SECRET legalább " + MIN_SECRET_BYTES + " bájt hosszú kell legyen");
        }
        this.secretKey = Keys.hmacShaKeyFor(secretBytes);
        this.expiration = properties.expiration();
        this.clock = clock;
    }

    public IssuedToken issue(String username, UserRoleEnum role) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(expiration);
        String token = Jwts.builder()
                .subject(username)
                .claim(ROLE_CLAIM, role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey)
                .compact();
        return new IssuedToken(token, expiresAt);
    }

    /**
     * Ellenőrzi az aláírást és a lejáratot, majd visszaadja a felhasználónevet.
     *
     * @throws io.jsonwebtoken.JwtException ha a token érvénytelen vagy lejárt
     * @throws IllegalArgumentException ha a token üres
     */
    public String validateAndGetUsername(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claims.getSubject();
    }
}
