package org.example.exception;

/** Hibás felhasználónév vagy jelszó, illetve letiltott fiók (HTTP 401). */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Hibás felhasználónév vagy jelszó");
    }
}
