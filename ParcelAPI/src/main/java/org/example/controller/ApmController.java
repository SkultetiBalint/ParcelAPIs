package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.ApmDTOs.ApmCreateDTO;
import org.example.models.dto.ApmDTOs.ApmResponseDTO;
import org.example.security.AppUserPrincipal;
import org.example.service.ApmService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Automaták")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/apms")
public class ApmController {

    private final ApmService apmService;

    @Operation(summary = "Automaták listája (minden bejelentkezett felhasználó)")
    @GetMapping
    public List<ApmResponseDTO> getApms() {
        return apmService.getAllApms();
    }

    @Operation(summary = "Új automata (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApmResponseDTO createApm(@Valid @RequestBody ApmCreateDTO dto,
                                    @AuthenticationPrincipal AppUserPrincipal actor) {
        return apmService.createApm(dto, actor);
    }

    @Operation(summary = "Automata aktiválása vagy inaktiválása (ADMIN)")
    @PatchMapping("/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    public ApmResponseDTO setActive(@PathVariable Long id,
                                    @RequestParam boolean value,
                                    @AuthenticationPrincipal AppUserPrincipal actor) {
        return apmService.setActive(id, value, actor);
    }
}
