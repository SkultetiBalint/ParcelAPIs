package org.example.exception;

import lombok.Getter;

import java.time.Duration;

/** Túl sok kérés rövid időn belül (HTTP 429). */
@Getter
public class TooManyRequestsException extends RuntimeException {

    private final Duration retryAfter;

    public TooManyRequestsException(Duration retryAfter) {
        super("Túl sok bejelentkezési kísérlet. Próbáld újra később.");
        this.retryAfter = retryAfter;
    }
}
