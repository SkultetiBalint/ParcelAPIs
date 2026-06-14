package org.example.controller;

import lombok.RequiredArgsConstructor;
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
import org.example.service.DataService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/gateway-api")
@RequiredArgsConstructor
public class GatewayController {

    private final DataService dataService;

    @GetMapping("/clients")
    public List<ClientResponseDTO> getClients() {
        return dataService.getClients();
    }

    @GetMapping("/clients/{id}")
    public ClientResponseDTO getClient(@PathVariable Long id) {
        return dataService.getClientById(id);
    }

    @PostMapping("/clients")
    public ClientResponseDTO createClient(@RequestBody ClientCreateDTO dto) {
        return dataService.createClient(dto);
    }

    @PutMapping("/clients")
    public ClientResponseDTO updateClient(@RequestBody ClientUpdateDTO dto) {
        return dataService.updateClient(dto);
    }

    @GetMapping("/apms")
    public List<ApmResponseDTO> getApms() {
        return dataService.getApms();
    }

    @PostMapping("/apms")
    public ApmResponseDTO createApm(
            @RequestBody ApmCreateDTO dto,
            @RequestParam(defaultValue = "admin") String performedBy
    ) {
        return dataService.createApm(dto, performedBy);
    }

    @PatchMapping("/apms/{id}/active")
    public ApmResponseDTO setApmActive(
            @PathVariable Long id,
            @RequestParam boolean value,
            @RequestParam(defaultValue = "admin") String performedBy
    ) {
        return dataService.setApmActive(id, value, performedBy);
    }

    @GetMapping("/parcels")
    public List<ParcelResponseDTO> getParcels() {
        return dataService.getParcels();
    }

    @GetMapping("/parcels/{id}")
    public ParcelResponseDTO getParcel(@PathVariable Long id) {
        return dataService.getParcelById(id);
    }

    @PostMapping("/parcels")
    public ParcelResponseDTO createParcel(@RequestBody ParcelCreateDTO dto) {
        return dataService.createParcel(dto);
    }

    @PutMapping("/parcels")
    public ParcelResponseDTO updateParcel(@RequestBody ParcelUpdateDTO dto) {
        return dataService.updateParcel(dto);
    }

    @PatchMapping("/parcels/{id}/deliver-to-apm")
    public ParcelResponseDTO deliverParcelToApm(@PathVariable Long id, @RequestBody ParcelDeliverToApmDTO dto) {
        return dataService.deliverParcelToApm(id, dto);
    }

    @PatchMapping("/parcels/{id}/pickup")
    public ParcelResponseDTO pickupParcel(@PathVariable Long id, @RequestBody ParcelPickupDTO dto) {
        return dataService.pickupParcel(id, dto);
    }

    @DeleteMapping("/parcels/{id}")
    public void deleteParcel(@PathVariable Long id) {
        dataService.deleteParcel(id);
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

    @GetMapping("/clients/{clientId}/notifications")
    public List<NotificationResponseDTO> getNotificationsByClient(@PathVariable Long clientId) {
        return dataService.getNotificationsByClient(clientId);
    }

    @PatchMapping("/notifications/{id}/read")
    public NotificationResponseDTO markNotificationAsRead(@PathVariable Long id) {
        return dataService.markNotificationAsRead(id);
    }

    @GetMapping("/parcels/{parcelId}/audit")
    public List<AuditLogResponseDTO> getParcelAuditLogs(@PathVariable Long parcelId) {
        return dataService.getParcelAuditLogs(parcelId);
    }

    @GetMapping("/dashboard/summary")
    public DashboardSummaryDTO getDashboardSummary() {
        return dataService.getDashboardSummary();
    }

    @GetMapping("/public/stats/active-apm-count")
    public Map<String, Long> getActiveApmCount() {
        return dataService.getActiveApmCount();
    }
}
