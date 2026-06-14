package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.models.repository.ApmRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Publikus statisztikai endpointok, amelyek nem igényelnek autentikációt.
 * Csak aggregált, nem érzékeny adatokat ad vissza (pl. számláló).
 * A SecurityConfig az /api/public/** útvonalat permitAll-ra állítja.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/public/stats")
public class PublicStatsController {

    private final ApmRepository apmRepository;

    @GetMapping("/active-apm-count")
    public Map<String, Long> getActiveApmCount() {
        return Map.of("count", apmRepository.countByActiveTrue());
    }
}
