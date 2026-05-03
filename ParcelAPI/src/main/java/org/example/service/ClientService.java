package org.example.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exception.NotFoundException;
import org.example.mapper.ClientMapper;
import org.example.models.dto.ClientDTOs.ClientCreateDTO;
import org.example.models.dto.ClientDTOs.ClientResponseDTO;
import org.example.models.dto.ClientDTOs.ClientUpdateDTO;
import org.example.models.dto.ClientDTOs.TopSenderDTO;
import org.example.models.entity.Client;
import org.example.models.enums.ClientRoleEnum;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.repository.ClientRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@AllArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;
    private final ClientMapper clientMapper;

    public List<ClientResponseDTO> getAllClients() {
        log.info("Fetching all ACTIVE clients");

        return clientMapper.toDTO(
                clientRepository.findAllByStatus(ClientStatusEnum.ACTIVE)
        );
    }

    public ClientResponseDTO getClientById(Long id) {
        log.info("Fetching ACTIVE client with id: {}", id);

        Client client = clientRepository.findByIdAndStatus(id, ClientStatusEnum.ACTIVE)
                .orElseThrow(() -> {
                    log.warn("Client not found or not ACTIVE: {}", id);
                    return new NotFoundException(
                            OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                            "Active client not found: " + id
                    );
                });

        return clientMapper.toDTO(client);
    }

    public Page<ClientResponseDTO> getClientsPaged(Pageable pageable) {
        return clientRepository.findAllByStatus(ClientStatusEnum.ACTIVE, pageable)
                .map(clientMapper::toDTO);
    }

    public List<String> getInactiveSenderEmailsLastMonth() {
        log.info("Fetching client emails with no parcels in the last 1 month");

        LocalDateTime oneMonthAgo = LocalDateTime.now().minusMonths(1);

        return clientRepository.findEmailsOfClientsWithNoParcelsSince(oneMonthAgo);
    }

    public List<TopSenderDTO> getTop3Senders() {
        log.info("Fetching top 3 clients by sent parcels");

        return clientRepository.findTopSenders(PageRequest.of(0, 3));
    }



    public ClientResponseDTO createClient(ClientCreateDTO dto) {
        log.info("Creating client with email: {}", dto.getEmail());

        Client client = clientMapper.toEntity(dto);
        client.setStatus(ClientStatusEnum.ACTIVE);
        client.setRole(dto.getRole() != null ? dto.getRole() : ClientRoleEnum.CLIENT);

        Client saved = clientRepository.save(client);

        log.info("Client created with id: {}", saved.getId());
        return clientMapper.toDTO(saved);
    }

    @Transactional
    public ClientResponseDTO updateClient(ClientUpdateDTO dto) {
        log.info("Updating client with id: {}", dto.getId());

        Client existing = clientRepository.findByIdAndStatus(dto.getId(), ClientStatusEnum.ACTIVE)
                .orElseThrow(() -> {
                    log.warn("Active client not found for update: {}", dto.getId());
                    return new NotFoundException(
                            OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                            "Active client not found: " + dto.getId()
                    );
                });

        clientMapper.updateEntity(dto, existing);
        if (dto.getRole() != null) {
            existing.setRole(dto.getRole());
        }

        log.info("Client updated: {}", dto.getId());
        return clientMapper.toDTO(existing);
    }

    @Transactional
    public void deleteClient(Long id) {
        log.warn("Soft deleting client with id: {}", id);

        Client client = clientRepository.findByIdAndStatus(id, ClientStatusEnum.ACTIVE)
                .orElseThrow(() -> {
                    log.warn("Active client not found for delete: {}", id);
                    return new NotFoundException(
                            OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                            "Active client not found: " + id
                    );
                });

        client.setStatus(ClientStatusEnum.INACTIVE);
        clientRepository.save(client);

        log.info("Client marked as INACTIVE: {}", id);
    }

    @Transactional
    public void disableClient(Long id) {
        log.warn("Disabling client with id: {}", id);

        Client client = clientRepository.findByIdAndStatus(id, ClientStatusEnum.ACTIVE)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                        "Active client not found: " + id
                ));

        client.setStatus(ClientStatusEnum.DISABLED);
        clientRepository.save(client);

        log.warn("Client DISABLED: {}", id);
    }

    @Transactional
    public void activateClient(Long id) {
        log.info("Re-activating client with id: {}", id);

        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                        "Client not found: " + id
                ));

        client.setStatus(ClientStatusEnum.ACTIVE);
        clientRepository.save(client);

        log.info("Client re-activated: {}", id);
    }
}
