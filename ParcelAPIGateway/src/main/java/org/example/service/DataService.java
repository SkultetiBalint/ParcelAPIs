package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.client.ParcelAPIClient;
import org.example.dto.ClientResponseDTO;
import org.example.dto.ParcelResponseDTO;
import org.example.dto.TrackingResponseDTO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DataService {

    private final ParcelAPIClient parcelAPIClient;

    public List<ClientResponseDTO> getClients() {
        return parcelAPIClient.getClients();
    }

    public List<ParcelResponseDTO> getParcels() {
        return parcelAPIClient.getParcels();
    }

    public List<ParcelResponseDTO> getParcelsBySender(String email) {
        return parcelAPIClient.getParcelsBySender(email);
    }

    public List<ParcelResponseDTO> getParcelsByReceiver(String email) {
        return parcelAPIClient.getParcelsByReceiver(email);
    }

    public List<TrackingResponseDTO> getTrackingsByParcel(Long parcelId, String sort) {
        return parcelAPIClient.getTrackingsByParcel(parcelId, sort);
    }
}