package org.example.service;

import org.example.exception.BadRequestException;
import org.example.exception.ConflictException;
import org.example.models.dto.UserDTOs.UserCreateDTO;
import org.example.models.dto.UserDTOs.UserResponseDTO;
import org.example.models.entity.AppUser;
import org.example.models.enums.AuditActionEnum;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.UserRoleEnum;
import org.example.models.repository.AppUserRepository;
import org.example.models.repository.ClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.example.support.TestFixtures.admin;
import static org.example.support.TestFixtures.client;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private AppUserRepository appUserRepository;
    @Mock private ClientRepository clientRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private UserService userService;

    private static UserCreateDTO dto(UserRoleEnum role, Long clientId) {
        return UserCreateDTO.builder().username("uj.felhasznalo").password("Jelszo1234").role(role)
                .clientId(clientId).build();
    }

    @Test
    void createsClientUser_withHashedPassword() {
        when(appUserRepository.existsByUsername("uj.felhasznalo")).thenReturn(false);
        when(appUserRepository.existsByClientId(1L)).thenReturn(false);
        when(clientRepository.findByIdAndStatus(1L, ClientStatusEnum.ACTIVE))
                .thenReturn(Optional.of(client(1L, "a@example.hu")));
        when(passwordEncoder.encode("Jelszo1234")).thenReturn("$2a$10$encoded");
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser saved = inv.getArgument(0);
            saved.setId(30L);
            return saved;
        });

        UserResponseDTO result = userService.createUser(dto(UserRoleEnum.CLIENT, 1L), admin());

        assertThat(result.getId()).isEqualTo(30L);
        assertThat(result.getClientId()).isEqualTo(1L);
        assertThat(result.isEnabled()).isTrue();
        verify(appUserRepository).save(argThat(u -> "$2a$10$encoded".equals(u.getPasswordHash())));
        verify(auditLogService).log(eq(AuditLogService.ENTITY_USER), eq(30L), eq(AuditActionEnum.CREATE),
                eq("admin"), anyString());
    }

    @Test
    void clientRoleRequiresClient() {
        when(appUserRepository.existsByUsername(anyString())).thenReturn(false);

        assertThatThrownBy(() -> userService.createUser(dto(UserRoleEnum.CLIENT, null), admin()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void staffRoleCannotHaveClient() {
        when(appUserRepository.existsByUsername(anyString())).thenReturn(false);

        assertThatThrownBy(() -> userService.createUser(dto(UserRoleEnum.OPERATOR, 1L), admin()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void duplicateUsernameIsConflict() {
        when(appUserRepository.existsByUsername("uj.felhasznalo")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(dto(UserRoleEnum.OPERATOR, null), admin()))
                .isInstanceOf(ConflictException.class);
        verify(appUserRepository, never()).save(any());
    }

    @Test
    void clientCanHaveOnlyOneAccount() {
        when(appUserRepository.existsByUsername(anyString())).thenReturn(false);
        when(appUserRepository.existsByClientId(1L)).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(dto(UserRoleEnum.CLIENT, 1L), admin()))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void adminCannotDisableOwnAccount() {
        AppUser self = new AppUser();
        self.setId(admin().getId());
        self.setUsername("admin");
        self.setRole(UserRoleEnum.ADMIN);
        when(appUserRepository.findById(self.getId())).thenReturn(Optional.of(self));

        assertThatThrownBy(() -> userService.setEnabled(self.getId(), false, admin()))
                .isInstanceOf(BadRequestException.class);
        assertThat(self.isEnabled()).isTrue();
    }

    @Test
    void disablesOtherAccount() {
        AppUser other = new AppUser();
        other.setId(7L);
        other.setUsername("operator2");
        other.setRole(UserRoleEnum.OPERATOR);
        when(appUserRepository.findById(7L)).thenReturn(Optional.of(other));

        assertThat(userService.setEnabled(7L, false, admin()).isEnabled()).isFalse();
        verify(auditLogService).log(eq(AuditLogService.ENTITY_USER), eq(7L), eq(AuditActionEnum.DEACTIVATE),
                eq("admin"), anyString());
    }
}
