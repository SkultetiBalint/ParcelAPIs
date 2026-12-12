package org.example.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Átvételi kód generálása kriptográfiailag biztonságos véletlenszámmal.
 * Az ábécé nem tartalmaz összetéveszthető karaktereket (0/O, 1/I), így
 * 32^8 (kb. 10^12) lehetséges kód van.
 */
@Component
public class PickupCodeGenerator {

    static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    static final int LENGTH = 8;

    private final SecureRandom random = new SecureRandom();

    public String generate() {
        StringBuilder code = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
