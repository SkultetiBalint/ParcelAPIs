package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.ApmDTOs.ApmCreateDTO;
import org.example.models.dto.ApmDTOs.ApmResponseDTO;
import org.example.service.ApmService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/apms")
public class ApmController {

    private final ApmService apmService;

    @GetMapping("/all")
    public List<ApmResponseDTO> getAllApms() {
        return apmService.getAllApms();
    }

    @PostMapping
    public ApmResponseDTO createApm(
            @Valid @RequestBody ApmCreateDTO dto,
            @RequestParam(defaultValue = "admin") String performedBy
    ) {
        return apmService.createApm(dto, performedBy);
    }

    @PatchMapping("/{id}/active")
    public ApmResponseDTO setActive(
            @PathVariable Long id,
            @RequestParam boolean value,
            @RequestParam(defaultValue = "admin") String performedBy
    ) {
        return apmService.setActive(id, value, performedBy);
    }
}
