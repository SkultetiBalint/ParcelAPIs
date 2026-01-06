package org.example.controller;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.example.models.dto.TrackingDTOs.TrackingCreateDTO;
import org.example.models.dto.TrackingDTOs.TrackingResponseDTO;
import org.example.models.dto.TrackingDTOs.TrackingUpdateDTO;
import org.example.service.TrackingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/trackings")
public class TrackingController {

    private final TrackingService trackingService;

    @GetMapping("/all")
    public List<TrackingResponseDTO> getAllTrackings() {
        return trackingService.getAllTrackings();
    }

    @GetMapping("/{id}")
    public TrackingResponseDTO getTrackingById(@PathVariable Long id) {
        return trackingService.getTrackingById(id);
    }

    @PostMapping
    public TrackingResponseDTO createTracking(@Valid @RequestBody TrackingCreateDTO dto) {
        return trackingService.createTracking(dto);
    }

    @PutMapping("/{id}")
    public TrackingResponseDTO updateTracking(
            @PathVariable Long id,
            @Valid @RequestBody TrackingUpdateDTO dto
    ) {
        return trackingService.updateTracking(id, dto);
    }

    @DeleteMapping("/{id}")
    public void deleteTracking(@PathVariable Long id) {
        trackingService.deleteTracking(id);
    }

    //2. Alkalmazás

    @GetMapping("/parcel/{parcelId}")
    public List<TrackingResponseDTO> getTrackingsByParcel(
            @PathVariable Long parcelId,
            @RequestParam(defaultValue = "asc") String sort
    ) {
        return trackingService.getTrackingsByParcel(parcelId, sort);
    }

}
