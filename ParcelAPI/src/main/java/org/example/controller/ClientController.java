package org.example.controller;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.example.models.dto.ClientDTOs.ClientCreateDTO;
import org.example.models.dto.ClientDTOs.ClientResponseDTO;
import org.example.models.dto.ClientDTOs.ClientUpdateDTO;
import org.example.models.dto.ClientDTOs.TopSenderDTO;
import org.example.service.ClientService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/clients")
public class ClientController {

    private final ClientService clientService;

    @GetMapping("/all")
    public List<ClientResponseDTO> getAllClients() {
        return clientService.getAllClients();
    }

    @GetMapping("/{id}")
    public ClientResponseDTO getClientById(@PathVariable Long id) {
        return clientService.getClientById(id);
    }

    @GetMapping  //?page=0&size=5
    public Page<ClientResponseDTO> getClientsPaged(
            @PageableDefault Pageable pageable
            ) {
        return clientService.getClientsPaged(pageable);
    }

    @GetMapping("/stats/inactive-last-month")
    public List<String> getClientsWithNoParcelsLastMonth() {
        return clientService.getInactiveSenderEmailsLastMonth();
    }

    @GetMapping("/stats/top-senders")
    public List<TopSenderDTO> getTopSenders() {
        return clientService.getTop3Senders();
    }


    @PostMapping
    public ClientResponseDTO createClient(@Valid @RequestBody ClientCreateDTO dto) {
        return clientService.createClient(dto);
    }

    @PutMapping()
    public ClientResponseDTO updateClient(@Valid @RequestBody ClientUpdateDTO dto) {
        return clientService.updateClient(dto);
    }

    @DeleteMapping("/{id}")
    public void deleteClient(@PathVariable Long id) {
        clientService.deleteClient(id);
    }
}