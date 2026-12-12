package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.ClientDTOs.ClientCreateDTO;
import org.example.models.dto.ClientDTOs.ClientResponseDTO;
import org.example.models.dto.ClientDTOs.ClientUpdateDTO;
import org.example.models.dto.ClientDTOs.TopSenderDTO;
import org.example.security.AppUserPrincipal;
import org.example.service.ClientService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Ügyfelek")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/clients")
@PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
public class ClientController {

    private final ClientService clientService;

    @Operation(summary = "Aktív ügyfelek listája")
    @GetMapping
    public List<ClientResponseDTO> getClients() {
        return clientService.getActiveClients();
    }

    @Operation(summary = "Aktív ügyfelek lapozva (?page=0&size=20)")
    @GetMapping("/page")
    public Page<ClientResponseDTO> getClientsPaged(@PageableDefault(size = 20) Pageable pageable) {
        return clientService.getClientsPaged(pageable);
    }

    @Operation(summary = "Ügyfél adatai")
    @GetMapping("/{id}")
    public ClientResponseDTO getClient(@PathVariable Long id) {
        return clientService.getClient(id);
    }

    @Operation(summary = "Az elmúlt egy hónapban csomagot nem feladó ügyfelek e-mail címe")
    @GetMapping("/stats/inactive-last-month")
    public List<String> getInactiveSenders() {
        return clientService.getInactiveSenderEmailsLastMonth();
    }

    @Operation(summary = "A három legtöbb csomagot feladó ügyfél")
    @GetMapping("/stats/top-senders")
    public List<TopSenderDTO> getTopSenders() {
        return clientService.getTopSenders();
    }

    @Operation(summary = "Új ügyfél")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientResponseDTO createClient(@Valid @RequestBody ClientCreateDTO dto,
                                          @AuthenticationPrincipal AppUserPrincipal actor) {
        return clientService.createClient(dto, actor);
    }

    @Operation(summary = "Ügyfél adatainak módosítása (az e-mail nem módosítható)")
    @PutMapping("/{id}")
    public ClientResponseDTO updateClient(@PathVariable Long id,
                                          @Valid @RequestBody ClientUpdateDTO dto,
                                          @AuthenticationPrincipal AppUserPrincipal actor) {
        return clientService.updateClient(id, dto, actor);
    }

    @Operation(summary = "Ügyfél inaktiválása (ADMIN)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deactivateClient(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal actor) {
        clientService.deactivateClient(id, actor);
    }
}
