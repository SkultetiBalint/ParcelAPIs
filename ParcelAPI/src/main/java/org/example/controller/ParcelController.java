package org.example.controller;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.example.models.dto.ParcelDTOs.ParcelCreateDTO;
import org.example.models.dto.ParcelDTOs.ParcelDeliverToApmDTO;
import org.example.models.dto.ParcelDTOs.ParcelPickupDTO;
import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.dto.ParcelDTOs.ParcelUpdateDTO;
import org.example.service.ParcelService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    @PutMapping
    public ParcelResponseDTO updateParcel(@Valid @RequestBody ParcelUpdateDTO dto) {
        return parcelService.updateParcel(dto);
    }

    @PatchMapping("/{id}/deliver-to-apm")
    public ParcelResponseDTO deliverToApm(@PathVariable Long id, @Valid @RequestBody ParcelDeliverToApmDTO dto) {
        return parcelService.deliverParcelToApm(id, dto);
    }

    @PatchMapping("/{id}/pickup")
    public ParcelResponseDTO pickupParcel(@PathVariable Long id, @Valid @RequestBody ParcelPickupDTO dto) {
        return parcelService.pickupParcel(id, dto);
    }

    @DeleteMapping("/{id}")
    public void deleteParcel(@PathVariable Long id) {
        parcelService.deleteParcel(id);
    }

    @GetMapping("/sender/{email}")
    public List<ParcelResponseDTO> getParcelsBySender(@PathVariable String email) {
        return parcelService.getParcelsBySenderEmail(email);
    }

    @GetMapping("/receiver/{email}")
    public List<ParcelResponseDTO> getParcelsByReceiver(@PathVariable String email) {
        return parcelService.getParcelsByReceiverEmail(email);
    }
}
