package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.client.ParcelAPIClient;
import org.example.dto.ApmResponseDTO;
import org.example.dto.ApmCreateDTO;
import org.example.dto.AuditLogResponseDTO;
import org.example.dto.ClientCreateDTO;
import org.example.dto.ClientResponseDTO;
import org.example.dto.ClientUpdateDTO;
import org.example.dto.DashboardSummaryDTO;
import org.example.dto.NotificationResponseDTO;
import org.example.dto.ParcelCreateDTO;
import org.example.dto.ParcelDeliverToApmDTO;
import org.example.dto.ParcelPickupDTO;
import org.example.dto.ParcelResponseDTO;
import org.example.dto.ParcelUpdateDTO;
import org.example.dto.TrackingResponseDTO;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DataService {

    private final ParcelAPIClient parcelAPIClient;

    public List<ClientResponseDTO> getClients() {
        return parcelAPIClient.getClients();
    }

    public ClientResponseDTO getClientById(Long id) {
        return parcelAPIClient.getClientById(id);
    }

    public ClientResponseDTO createClient(ClientCreateDTO dto) {
        return parcelAPIClient.createClient(dto);
    }

    public ClientResponseDTO updateClient(ClientUpdateDTO dto) {
        return parcelAPIClient.updateClient(dto);
    }

    public List<ParcelResponseDTO> getParcels() {
        return parcelAPIClient.getParcels();
    }

    public ParcelResponseDTO getParcelById(Long id) {
        return parcelAPIClient.getParcelById(id);
    }

    public ParcelResponseDTO createParcel(ParcelCreateDTO dto) {
        return parcelAPIClient.createParcel(dto);
    }

    public ParcelResponseDTO updateParcel(ParcelUpdateDTO dto) {
        return parcelAPIClient.updateParcel(dto);
    }

    public ParcelResponseDTO deliverParcelToApm(Long id, ParcelDeliverToApmDTO dto) {
        return parcelAPIClient.deliverParcelToApm(id, dto);
    }

    public ParcelResponseDTO pickupParcel(Long id, ParcelPickupDTO dto) {
        return parcelAPIClient.pickupParcel(id, dto);
    }

    public void deleteParcel(Long id) {
        parcelAPIClient.deleteParcel(id);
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

    public List<ApmResponseDTO> getApms() {
        return parcelAPIClient.getApms();
    }

    public ApmResponseDTO createApm(ApmCreateDTO dto, String performedBy) {
        return parcelAPIClient.createApm(dto, performedBy);
    }

    public ApmResponseDTO setApmActive(Long id, boolean value, String performedBy) {
        return parcelAPIClient.setApmActive(id, value, performedBy);
    }

    public List<NotificationResponseDTO> getNotificationsByClient(Long clientId) {
        return parcelAPIClient.getNotificationsByClient(clientId);
    }

    public NotificationResponseDTO markNotificationAsRead(Long id) {
        return parcelAPIClient.markNotificationAsRead(id);
    }

    public List<AuditLogResponseDTO> getParcelAuditLogs(Long parcelId) {
        return parcelAPIClient.getParcelAuditLogs(parcelId);
    }

    public DashboardSummaryDTO getDashboardSummary() {
        return parcelAPIClient.getDashboardSummary();
    }

    public Map<String, Long> getActiveApmCount() {
        return parcelAPIClient.getActiveApmCount();
    }
}
