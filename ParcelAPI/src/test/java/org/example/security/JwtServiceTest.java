package org.example.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.example.config.JwtProperties;
import org.example.models.enums.UserRoleEnum;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.example.support.TestFixtures.CLOCK;
import static org.example.support.TestFixtures.NOW;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-that-is-at-least-32-bytes";

    private static JwtService service(String secret, Clock clock) {
        return new JwtService(new JwtProperties(secret, Duration.ofHours(1)), clock);
    }

    @Test
    void issuedTokenIsValidAndCarriesUsername() {
        JwtService jwt = service(SECRET, CLOCK);

        IssuedToken token = jwt.issue("operator", UserRoleEnum.OPERATOR);

        assertThat(token.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(1)));
        assertThat(jwt.validateAndGetUsername(token.token())).isEqualTo("operator");
    }

    @Test
    void expiredTokenIsRejected() {
        IssuedToken token = service(SECRET, CLOCK).issue("operator", UserRoleEnum.OPERATOR);
        JwtService later = service(SECRET, Clock.fixed(NOW.plus(Duration.ofHours(2)), ZoneOffset.UTC));

        assertThatThrownBy(() -> later.validateAndGetUsername(token.token()))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokenSignedWithOtherKeyIsRejected() {
        IssuedToken foreign = service("another-secret-key-that-is-also-32-bytes-long", CLOCK)
                .issue("admin", UserRoleEnum.ADMIN);

        assertThatThrownBy(() -> service(SECRET, CLOCK).validateAndGetUsername(foreign.token()))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void tokenWithModifiedPayloadIsRejected() {
        JwtService jwt = service(SECRET, CLOCK);
        String[] parts = jwt.issue("client1", UserRoleEnum.CLIENT).token().split("\\.");
        String forged = parts[0] + "." + base64Url("{\"sub\":\"admin\",\"role\":\"ADMIN\"}") + "." + parts[2];

        assertThatThrownBy(() -> jwt.validateAndGetUsername(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void unsignedTokenIsRejected() {
        String unsigned = base64Url("{\"alg\":\"none\"}") + "." + base64Url("{\"sub\":\"admin\"}") + ".";

        assertThatThrownBy(() -> service(SECRET, CLOCK).validateAndGetUsername(unsigned))
                .isInstanceOf(JwtException.class);
    }

    private static String base64Url(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void shortSecretIsRefusedAtStartup() {
        assertThatThrownBy(() -> service("too-short", CLOCK)).isInstanceOf(IllegalStateException.class);
    }
}
