package org.example.controller;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.example.models.dto.ParcelDTOs.ParcelCreateDTO;
import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.dto.ParcelDTOs.ParcelUpdateDTO;
import org.example.service.ParcelService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/parcels")
public class ParcelController {

    private final ParcelService parcelService;

    @GetMapping("/all")
    public List<ParcelResponseDTO> getAllParcels() {
        return parcelService.getAllParcels();
    }

    @GetMapping("/{id}")
    public ParcelResponseDTO getParcelById(@PathVariable Long id) {
        return parcelService.getParcelById(id);
    }

    @PostMapping
    public ParcelResponseDTO createParcel(@Valid @RequestBody ParcelCreateDTO dto) {
        return parcelService.createParcel(dto);
    }

    @PutMapping()
    public ParcelResponseDTO updateParcel(
            @Valid @RequestBody ParcelUpdateDTO dto
    ) {
        return parcelService.updateParcel(dto);
    }

    @DeleteMapping("/{id}")
    public void deleteParcel(@PathVariable Long id) {
        parcelService.deleteParcel(id);
    }

    //2. Alkalmazás

    @GetMapping("/sender/{email}")
    public List<ParcelResponseDTO> getParcelsBySender(@PathVariable String email) {
        return parcelService.getParcelsBySenderEmail(email);
    }

    @GetMapping("/receiver/{email}")
    public List<ParcelResponseDTO> getParcelsByReceiver(@PathVariable String email) {
        return parcelService.getParcelsByReceiverEmail(email);
    }
}
