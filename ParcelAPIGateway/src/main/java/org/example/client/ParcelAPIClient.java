package org.example.client;

import org.example.config.ParcelAPIConfig;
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
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@FeignClient(
        name = "data-service",
        url = "${data.service.base-url}",
        path = "/api",
        configuration = ParcelAPIConfig.class
)
public interface ParcelAPIClient {

    @GetMapping("/clients/all")
    List<ClientResponseDTO> getClients();

    @GetMapping("/clients/{id}")
    ClientResponseDTO getClientById(@PathVariable Long id);

    @PostMapping("/clients")
    ClientResponseDTO createClient(@RequestBody ClientCreateDTO dto);

    @PutMapping("/clients")
    ClientResponseDTO updateClient(@RequestBody ClientUpdateDTO dto);

    @GetMapping("/parcels/all")
    List<ParcelResponseDTO> getParcels();

    @GetMapping("/parcels/{id}")
    ParcelResponseDTO getParcelById(@PathVariable Long id);

    @PostMapping("/parcels")
    ParcelResponseDTO createParcel(@RequestBody ParcelCreateDTO dto);

    @PutMapping("/parcels")
    ParcelResponseDTO updateParcel(@RequestBody ParcelUpdateDTO dto);

    @PatchMapping("/parcels/{id}/deliver-to-apm")
    ParcelResponseDTO deliverParcelToApm(@PathVariable Long id, @RequestBody ParcelDeliverToApmDTO dto);

    @PatchMapping("/parcels/{id}/pickup")
    ParcelResponseDTO pickupParcel(@PathVariable Long id, @RequestBody ParcelPickupDTO dto);

    @DeleteMapping("/parcels/{id}")
    void deleteParcel(@PathVariable Long id);

    @GetMapping("/parcels/sender/{email}")
    List<ParcelResponseDTO> getParcelsBySender(@PathVariable String email);

    @GetMapping("/parcels/receiver/{email}")
    List<ParcelResponseDTO> getParcelsByReceiver(@PathVariable String email);

    @GetMapping("/trackings/parcel/{parcelId}")
    List<TrackingResponseDTO> getTrackingsByParcel(
            @PathVariable Long parcelId,
            @RequestParam(defaultValue = "asc") String sort
    );

    @GetMapping("/apms/all")
    List<ApmResponseDTO> getApms();

    @PostMapping("/apms")
    ApmResponseDTO createApm(@RequestBody ApmCreateDTO dto, @RequestParam String performedBy);

    @PatchMapping("/apms/{id}/active")
    ApmResponseDTO setApmActive(
            @PathVariable Long id,
            @RequestParam("value") boolean value,
            @RequestParam("performedBy") String performedBy
    );

    @GetMapping("/notifications/client/{clientId}")
    List<NotificationResponseDTO> getNotificationsByClient(@PathVariable Long clientId);

    @PatchMapping("/notifications/{id}/read")
    NotificationResponseDTO markNotificationAsRead(@PathVariable Long id);

    @GetMapping("/audit/parcel/{parcelId}")
    List<AuditLogResponseDTO> getParcelAuditLogs(@PathVariable Long parcelId);

    @GetMapping("/dashboard/summary")
    DashboardSummaryDTO getDashboardSummary();

    @GetMapping("/public/stats/active-apm-count")
    Map<String, Long> getActiveApmCount();
}
