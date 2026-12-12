package org.example.service;

import org.example.exception.ConflictException;
import org.example.exception.NotFoundException;
import org.example.mapper.ClientMapperImpl;
import org.example.models.dto.ClientDTOs.ClientCreateDTO;
import org.example.models.dto.ClientDTOs.ClientResponseDTO;
import org.example.models.dto.ClientDTOs.ClientUpdateDTO;
import org.example.models.entity.AppUser;
import org.example.models.entity.Client;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.repository.AppUserRepository;
import org.example.models.repository.ClientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.example.support.TestFixtures.CLOCK;
import static org.example.support.TestFixtures.client;
import static org.example.support.TestFixtures.operator;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {

    @Mock private ClientRepository clientRepository;
    @Mock private AppUserRepository appUserRepository;
    @Mock private AuditLogService auditLogService;

    private ClientService clientService;

    @BeforeEach
    void setUp() {
        clientService = new ClientService(clientRepository, appUserRepository, new ClientMapperImpl(),
                auditLogService, CLOCK);
    }

    private static ClientCreateDTO createDto(String email) {
        return ClientCreateDTO.builder().clientName("Teszt Elek").address("Fő utca 1.").zipcode("1011")
                .city("Budapest").phone("+36301112233").email(email).build();
    }

    @Test
    void createClient_normalisesEmailAndActivates() {
        when(clientRepository.existsByEmail("teszt.elek@example.hu")).thenReturn(false);
        when(clientRepository.save(any(Client.class))).thenAnswer(inv -> {
            Client saved = inv.getArgument(0);
            saved.setId(11L);
            return saved;
        });

        ClientResponseDTO dto = clientService.createClient(createDto(" Teszt.Elek@Example.HU "), operator());

        assertThat(dto.getId()).isEqualTo(11L);
        assertThat(dto.getEmail()).isEqualTo("teszt.elek@example.hu");
        assertThat(dto.getStatus()).isEqualTo(ClientStatusEnum.ACTIVE);
    }

    @Test
    void createClient_duplicateEmailIsConflict() {
        when(clientRepository.existsByEmail("teszt.elek@example.hu")).thenReturn(true);

        assertThatThrownBy(() -> clientService.createClient(createDto("teszt.elek@example.hu"), operator()))
                .isInstanceOf(ConflictException.class);
        verify(clientRepository, never()).save(any());
    }

    @Test
    void updateClient_onlyChangesProvidedFields_andNeverEmail() {
        Client existing = client(1L, "anna@example.hu");
        when(clientRepository.findByIdAndStatus(1L, ClientStatusEnum.ACTIVE)).thenReturn(Optional.of(existing));

        clientService.updateClient(1L, ClientUpdateDTO.builder().city("Szeged").build(), operator());

        assertThat(existing.getCity()).isEqualTo("Szeged");
        assertThat(existing.getAddress()).isEqualTo("Fő utca 1.");
        assertThat(existing.getEmail()).isEqualTo("anna@example.hu");
    }

    @Test
    void deactivateClient_alsoDisablesLinkedLogin() {
        Client existing = client(1L, "anna@example.hu");
        AppUser login = new AppUser();
        login.setEnabled(true);
        when(clientRepository.findByIdAndStatus(1L, ClientStatusEnum.ACTIVE)).thenReturn(Optional.of(existing));
        when(appUserRepository.findByClientId(1L)).thenReturn(Optional.of(login));

        clientService.deactivateClient(1L, operator());

        assertThat(existing.getStatus()).isEqualTo(ClientStatusEnum.INACTIVE);
        assertThat(login.isEnabled()).isFalse();
    }

    @Test
    void inactiveClientIsNotFound() {
        when(clientRepository.findByIdAndStatus(5L, ClientStatusEnum.ACTIVE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.getClient(5L)).isInstanceOf(NotFoundException.class);
    }
}
