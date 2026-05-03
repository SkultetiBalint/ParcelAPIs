package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.DashboardDTOs.DashboardSummaryDTO;
import org.example.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dashboard", description = "Aggregált statisztikák az áttekintő oldalhoz")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "Dashboard összefoglaló",
            description = "Egyetlen kéréssel visszaadja az összes statisztikát: csomag számlálók, "
                    + "státusz lebontás, napi időbeli lefutás, top kihasználtságú APM-ek és legutóbbi csomagok.")
    @GetMapping("/summary")
    public DashboardSummaryDTO getSummary() {
        return dashboardService.getSummary();
    }
}
