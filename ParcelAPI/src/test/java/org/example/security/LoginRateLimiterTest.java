package org.example.security;

import org.example.config.LoginRateLimitProperties;
import org.example.exception.TooManyRequestsException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.example.support.TestFixtures.NOW;

class LoginRateLimiterTest {

    /** Léptethető óra a időablak teszteléséhez. */
    private static final class MutableClock extends Clock {
        private Instant instant = NOW;

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    private final MutableClock clock = new MutableClock();
    private final LoginRateLimiter limiter =
            new LoginRateLimiter(new LoginRateLimitProperties(3, Duration.ofMinutes(1)), clock);

    @Test
    void allowsAttemptsUpToTheLimit() {
        assertThatCode(() -> {
            limiter.recordAttempt("10.0.0.1");
            limiter.recordAttempt("10.0.0.1");
            limiter.recordAttempt("10.0.0.1");
        }).doesNotThrowAnyException();
    }

    @Test
    void blocksAttemptOverTheLimit_withRetryAfter() {
        for (int i = 0; i < 3; i++) {
            limiter.recordAttempt("10.0.0.1");
        }
        clock.advance(Duration.ofSeconds(20));

        assertThatThrownBy(() -> limiter.recordAttempt("10.0.0.1"))
                .isInstanceOf(TooManyRequestsException.class)
                .satisfies(ex -> assertThat(((TooManyRequestsException) ex).getRetryAfter())
                        .isEqualTo(Duration.ofSeconds(40)));
    }

    @Test
    void keysAreIndependent() {
        for (int i = 0; i < 3; i++) {
            limiter.recordAttempt("10.0.0.1");
        }

        assertThatCode(() -> limiter.recordAttempt("10.0.0.2")).doesNotThrowAnyException();
    }

    @Test
    void windowExpiryResetsTheCounter() {
        for (int i = 0; i < 3; i++) {
            limiter.recordAttempt("10.0.0.1");
        }
        clock.advance(Duration.ofMinutes(1));

        assertThatCode(() -> limiter.recordAttempt("10.0.0.1")).doesNotThrowAnyException();
    }

    @Test
    void successfulLoginResetsTheCounter() {
        for (int i = 0; i < 3; i++) {
            limiter.recordAttempt("10.0.0.1");
        }
        limiter.reset("10.0.0.1");

        assertThatCode(() -> limiter.recordAttempt("10.0.0.1")).doesNotThrowAnyException();
    }
}
