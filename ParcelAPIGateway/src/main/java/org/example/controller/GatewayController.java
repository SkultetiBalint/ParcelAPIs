package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.dto.ClientResponseDTO;
import org.example.dto.ParcelResponseDTO;
import org.example.dto.TrackingResponseDTO;
import org.example.service.DataService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/gateway-api")
@RequiredArgsConstructor
public class GatewayController {

    private final DataService dataService;

    @GetMapping("/clients")
    public List<ClientResponseDTO> getClients() {
        return dataService.getClients();
    }

    @GetMapping("/parcels")
    public List<ParcelResponseDTO> getParcels() {
        return dataService.getParcels();
    }

    @GetMapping("/clients/{email}/sent-parcels")
    public List<ParcelResponseDTO> getSentParcels(@PathVariable String email) {
        return dataService.getParcelsBySender(email);
    }

    @GetMapping("/clients/{email}/received-parcels")
    public List<ParcelResponseDTO> getReceivedParcels(@PathVariable String email) {
        return dataService.getParcelsByReceiver(email);
    }

    @GetMapping("/parcels/{parcelId}/trackings")
    public List<TrackingResponseDTO> getParcelTrackings(
            @PathVariable Long parcelId,
            @RequestParam(defaultValue = "asc") String sort
    ) {
        return dataService.getTrackingsByParcel(parcelId, sort);
    }
}

//authot gatewaybe
//ParcelAPI-Gateway