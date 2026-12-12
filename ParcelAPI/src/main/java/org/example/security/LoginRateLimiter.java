package org.example.security;

import org.example.config.LoginRateLimitProperties;
import org.example.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Egyszerű, memóriában tárolt fix ablakos rate limiter a bejelentkezéshez.
 * Kulcs: a hívó IP-címe. Egy példányos telepítéshez elegendő; több példánynál
 * közös tárolóra (pl. Redis) kellene cserélni (lásd docs/05_security_ops/threat_model.md).
 */
@Component
public class LoginRateLimiter {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final int maxAttempts;
    private final Duration window;
    private final Clock clock;
    private final Map<String, AttemptWindow> windows = new ConcurrentHashMap<>();

    public LoginRateLimiter(LoginRateLimitProperties properties, Clock clock) {
        this.maxAttempts = properties.maxAttempts();
        this.window = properties.window();
        this.clock = clock;
    }

    /**
     * Rögzít egy kísérletet. Ha az ablakon belüli kísérletek száma túllépi a
     * korlátot, {@link TooManyRequestsException}-t dob.
     */
    public void recordAttempt(String key) {
        Instant now = clock.instant();
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.entrySet().removeIf(e -> isExpired(e.getValue(), now));
        }
        AttemptWindow current = windows.compute(key, (k, existing) ->
                existing == null || isExpired(existing, now)
                        ? new AttemptWindow(now, 1)
                        : new AttemptWindow(existing.start(), existing.count() + 1));
        if (current.count() > maxAttempts) {
            throw new TooManyRequestsException(Duration.between(now, current.start().plus(window)));
        }
    }

    /** Sikeres bejelentkezés után a számláló nullázódik. */
    public void reset(String key) {
        windows.remove(key);
    }

    private boolean isExpired(AttemptWindow attemptWindow, Instant now) {
        return !now.isBefore(attemptWindow.start().plus(window));
    }

    private record AttemptWindow(Instant start, int count) {
    }
}
