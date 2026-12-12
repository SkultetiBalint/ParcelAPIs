package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.models.repository.ApmRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Bejelentkezés nélkül elérhető, kizárólag aggregált (nem személyes) adat.
 * A SecurityConfig az /api/v1/public/** útvonalat engedi hitelesítés nélkül.
 */
@Tag(name = "Publikus")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/public/stats")
public class PublicStatsController {

    private final ApmRepository apmRepository;

    @Operation(summary = "Aktív automaták száma (bejelentkezés nélkül)")
    @GetMapping("/active-apm-count")
    public Map<String, Long> getActiveApmCount() {
        return Map.of("count", apmRepository.countByActiveTrue());
    }
}
