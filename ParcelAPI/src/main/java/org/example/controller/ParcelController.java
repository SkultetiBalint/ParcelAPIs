package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.AuditDTOs.AuditLogResponseDTO;
import org.example.models.dto.ParcelDTOs.ParcelCreateDTO;
import org.example.models.dto.ParcelDTOs.ParcelDeliverToApmDTO;
import org.example.models.dto.ParcelDTOs.ParcelPickupDTO;
import org.example.models.dto.ParcelDTOs.ParcelResponseDTO;
import org.example.models.dto.ParcelDTOs.ParcelStatusChangeDTO;
import org.example.models.dto.ParcelDTOs.ParcelUpdateDTO;
import org.example.models.dto.ParcelDTOs.PickupCodeResponseDTO;
import org.example.models.dto.TrackingDTOs.TrackingResponseDTO;
import org.example.security.AppUserPrincipal;
import org.example.service.AuditLogService;
import org.example.service.ParcelService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Csomagok kezelése. Az ügyfél (CLIENT) csak azokat a csomagokat látja, amelyeknek
 * feladója vagy címzettje; idegen csomagra 404 a válasz (lásd ParcelService).
 */
@Tag(name = "Csomagok")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/parcels")
public class ParcelController {

    private static final String STAFF = "hasAnyRole('ADMIN', 'OPERATOR')";

    private final ParcelService parcelService;
    private final AuditLogService auditLogService;

    @Operation(summary = "Csomagok listája", description = "Munkatársnak az összes, ügyfélnek a saját csomagjai.")
    @GetMapping
    public List<ParcelResponseDTO> getParcels(@AuthenticationPrincipal AppUserPrincipal actor) {
        return parcelService.getParcels(actor);
    }

    @Operation(summary = "Csomag adatai")
    @GetMapping("/{id}")
    public ParcelResponseDTO getParcel(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        return parcelService.getParcel(id, actor);
    }

    @Operation(summary = "Csomag nyomkövetési eseményei",
            description = "Rendezés: sort=asc (alapértelmezett) vagy desc.")
    @GetMapping("/{id}/trackings")
    public List<TrackingResponseDTO> getTrackings(@PathVariable Long id,
                                                  @RequestParam(defaultValue = "asc")
                                                  @Pattern(regexp = "asc|desc",
                                                          message = "A sort értéke asc vagy desc lehet")
                                                  String sort,
                                                  @AuthenticationPrincipal AppUserPrincipal actor) {
        return parcelService.getTrackings(id, "desc".equals(sort), actor);
    }

    @Operation(summary = "Átvételi kód (csak a címzett ügyfél, átvehető állapotban)")
    @GetMapping("/{id}/pickup-code")
    @PreAuthorize("hasRole('CLIENT')")
    public PickupCodeResponseDTO getPickupCode(@PathVariable Long id,
                                               @AuthenticationPrincipal AppUserPrincipal actor) {
        return parcelService.getPickupCode(id, actor);
    }

    @Operation(summary = "Csomag auditnaplója (ADMIN, OPERATOR)")
    @GetMapping("/{id}/audit")
    @PreAuthorize(STAFF)
    public List<AuditLogResponseDTO> getAudit(@PathVariable Long id) {
        return auditLogService.getLogsForEntity(AuditLogService.ENTITY_PARCEL, id);
    }

    @Operation(summary = "Új csomag felvétele (ADMIN, OPERATOR)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(STAFF)
    public ParcelResponseDTO createParcel(@Valid @RequestBody ParcelCreateDTO dto,
                                          @AuthenticationPrincipal AppUserPrincipal actor) {
        return parcelService.createParcel(dto, actor);
    }

    @Operation(summary = "Csomag adatainak módosítása kiszállítás előtt (ADMIN, OPERATOR)")
    @PutMapping("/{id}")
    @PreAuthorize(STAFF)
    public ParcelResponseDTO updateParcel(@PathVariable Long id,
                                          @Valid @RequestBody ParcelUpdateDTO dto,
                                          @AuthenticationPrincipal AppUserPrincipal actor) {
        return parcelService.updateParcel(id, dto, actor);
    }

    @Operation(summary = "Szállítási állapot rögzítése: IN_TRANSIT vagy AT_DEPOT (ADMIN, OPERATOR)")
    @PatchMapping("/{id}/status")
    @PreAuthorize(STAFF)
    public ParcelResponseDTO changeStatus(@PathVariable Long id,
                                          @Valid @RequestBody ParcelStatusChangeDTO dto,
                                          @AuthenticationPrincipal AppUserPrincipal actor) {
        return parcelService.changeTransportStatus(id, dto, actor);
    }

    @Operation(summary = "Behelyezés automatába (ADMIN, OPERATOR)",
            description = "Ellenőrzi a kapacitást, átvételi kódot és határidőt generál.")
    @PatchMapping("/{id}/deliver-to-apm")
    @PreAuthorize(STAFF)
    public ParcelResponseDTO deliverToApm(@PathVariable Long id,
                                          @Valid @RequestBody ParcelDeliverToApmDTO dto,
                                          @AuthenticationPrincipal AppUserPrincipal actor) {
        return parcelService.deliverParcelToApm(id, dto, actor);
    }

    @Operation(summary = "Átvétel kóddal (munkatárs vagy a címzett ügyfél)")
    @PatchMapping("/{id}/pickup")
    public ParcelResponseDTO pickup(@PathVariable Long id,
                                    @Valid @RequestBody ParcelPickupDTO dto,
                                    @AuthenticationPrincipal AppUserPrincipal actor) {
        return parcelService.pickupParcel(id, dto, actor);
    }

    @Operation(summary = "Lejárt csomag visszaküldése a feladónak (ADMIN, OPERATOR)")
    @PatchMapping("/{id}/return")
    @PreAuthorize(STAFF)
    public ParcelResponseDTO returnToSender(@PathVariable Long id,
                                            @AuthenticationPrincipal AppUserPrincipal actor) {
        return parcelService.returnToSender(id, actor);
    }

    @Operation(summary = "Még fel nem dolgozott (REGISTERED) csomag törlése (ADMIN)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteParcel(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        parcelService.deleteParcel(id, actor);
    }
}
