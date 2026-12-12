package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exception.ConflictException;
import org.example.exception.NotFoundException;
import org.example.mapper.ClientMapper;
import org.example.models.dto.ClientDTOs.ClientCreateDTO;
import org.example.models.dto.ClientDTOs.ClientResponseDTO;
import org.example.models.dto.ClientDTOs.ClientUpdateDTO;
import org.example.models.dto.ClientDTOs.TopSenderDTO;
import org.example.models.entity.Client;
import org.example.models.enums.AuditActionEnum;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.repository.AppUserRepository;
import org.example.models.repository.ClientRepository;
import org.example.security.AppUserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Ügyfelek kezelése (ADMIN, OPERATOR). A naplóba csak az ügyfél azonosítója
 * kerül, személyes adat (név, e-mail) nem.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClientService {

    private static final int TOP_SENDER_LIMIT = 3;

    private final ClientRepository clientRepository;
    private final AppUserRepository appUserRepository;
    private final ClientMapper clientMapper;
    private final AuditLogService auditLogService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<ClientResponseDTO> getActiveClients() {
        return clientMapper.toDTO(clientRepository.findAllByStatusOrderByClientNameAsc(ClientStatusEnum.ACTIVE));
    }

    @Transactional(readOnly = true)
    public Page<ClientResponseDTO> getClientsPaged(Pageable pageable) {
        return clientRepository.findAllByStatus(ClientStatusEnum.ACTIVE, pageable).map(clientMapper::toDTO);
    }

    @Transactional(readOnly = true)
    public ClientResponseDTO getClient(Long id) {
        return clientMapper.toDTO(getActiveClient(id));
    }

    @Transactional(readOnly = true)
    public List<String> getInactiveSenderEmailsLastMonth() {
        return clientRepository.findEmailsOfClientsWithNoParcelsSince(LocalDateTime.now(clock).minusMonths(1));
    }

    @Transactional(readOnly = true)
    public List<TopSenderDTO> getTopSenders() {
        return clientRepository.findTopSenders(PageRequest.of(0, TOP_SENDER_LIMIT));
    }

    @Transactional
    public ClientResponseDTO createClient(ClientCreateDTO dto, AppUserPrincipal actor) {
        String email = dto.getEmail().trim().toLowerCase(Locale.ROOT);
        if (clientRepository.existsByEmail(email)) {
            throw new ConflictException(OwnStatusCodeEnum.CONFLICT, "Ezzel az e-mail címmel már van ügyfél.");
        }
        Client client = clientMapper.toEntity(dto);
        client.setEmail(email);
        client.setStatus(ClientStatusEnum.ACTIVE);
        Client saved = clientRepository.save(client);
        auditLogService.log(AuditLogService.ENTITY_CLIENT, saved.getId(), AuditActionEnum.CREATE,
                actor.getUsername(), "Ügyfél létrehozva");
        log.info("Ügyfél létrehozva (clientId={})", saved.getId());
        return clientMapper.toDTO(saved);
    }

    @Transactional
    public ClientResponseDTO updateClient(Long id, ClientUpdateDTO dto, AppUserPrincipal actor) {
        Client client = getActiveClient(id);
        clientMapper.updateEntity(dto, client);
        auditLogService.log(AuditLogService.ENTITY_CLIENT, client.getId(), AuditActionEnum.UPDATE,
                actor.getUsername(), "Ügyfél adatai módosítva");
        return clientMapper.toDTO(client);
    }

    /**
     * Logikai törlés: az ügyfél INACTIVE lesz, a korábbi csomagjai megmaradnak,
     * a hozzá tartozó bejelentkezési fiók pedig letiltásra kerül.
     */
    @Transactional
    public void deactivateClient(Long id, AppUserPrincipal actor) {
        Client client = getActiveClient(id);
        client.setStatus(ClientStatusEnum.INACTIVE);
        appUserRepository.findByClientId(client.getId()).ifPresent(user -> user.setEnabled(false));
        auditLogService.log(AuditLogService.ENTITY_CLIENT, client.getId(), AuditActionEnum.DEACTIVATE,
                actor.getUsername(), "Ügyfél inaktiválva");
    }

    private Client getActiveClient(Long id) {
        return clientRepository.findByIdAndStatus(id, ClientStatusEnum.ACTIVE)
                .orElseThrow(() -> new NotFoundException(OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                        "Az ügyfél nem található."));
    }
}
