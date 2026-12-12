package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.DashboardDTOs.DashboardSummaryDTO;
import org.example.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dashboard", description = "Aggregált statisztikák az áttekintő oldalhoz")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/dashboard")
@PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "Dashboard összefoglaló (ADMIN, OPERATOR)",
            description = "Csomagszámlálók, státusz szerinti bontás, napi lefutás, "
                    + "legjobban kihasznált automaták és a legutóbbi csomagok egy kérésben.")
    @GetMapping("/summary")
    public DashboardSummaryDTO getSummary() {
        return dashboardService.getSummary();
    }
}
