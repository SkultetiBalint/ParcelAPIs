package org.example.client;

import org.example.config.ParcelAPIConfig;
import org.example.dto.ClientResponseDTO;
import org.example.dto.ParcelResponseDTO;
import org.example.dto.TrackingResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(
        name = "data-service",
        url = "${data.service.base-url}",
        path = "/api",
        configuration = ParcelAPIConfig.class
)
public interface ParcelAPIClient {

    @GetMapping("/clients/all")
    List<ClientResponseDTO> getClients();

    @GetMapping("/parcels/all")
    List<ParcelResponseDTO> getParcels();

    @GetMapping("/parcels/sender/{email}")
    List<ParcelResponseDTO> getParcelsBySender(@PathVariable String email);

    @GetMapping("/parcels/receiver/{email}")
    List<ParcelResponseDTO> getParcelsByReceiver(@PathVariable String email);

    @GetMapping("/trackings/parcel/{parcelId}")
    List<TrackingResponseDTO> getTrackingsByParcel(
            @PathVariable Long parcelId,
            @RequestParam(defaultValue = "asc") String sort
    );
}