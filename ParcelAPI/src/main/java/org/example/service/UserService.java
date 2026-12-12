package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.exception.BadRequestException;
import org.example.exception.ConflictException;
import org.example.exception.NotFoundException;
import org.example.models.dto.UserDTOs.UserCreateDTO;
import org.example.models.dto.UserDTOs.UserResponseDTO;
import org.example.models.entity.AppUser;
import org.example.models.entity.Client;
import org.example.models.enums.AuditActionEnum;
import org.example.models.enums.ClientStatusEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.enums.UserRoleEnum;
import org.example.models.repository.AppUserRepository;
import org.example.models.repository.ClientRepository;
import org.example.security.AppUserPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Bejelentkezési fiókok kezelése (csak ADMIN). CLIENT fiók mindig egy aktív
 * ügyfélhez tartozik, ügyfélenként legfeljebb egy.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final AppUserRepository appUserRepository;
    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<UserResponseDTO> getUsers() {
        return appUserRepository.findAllByOrderByUsernameAsc().stream()
                .map(UserService::toDto)
                .toList();
    }

    @Transactional
    public UserResponseDTO createUser(UserCreateDTO dto, AppUserPrincipal actor) {
        if (appUserRepository.existsByUsername(dto.getUsername())) {
            throw new ConflictException(OwnStatusCodeEnum.CONFLICT, "Ez a felhasználónév már foglalt.");
        }
        Client client = resolveClient(dto);

        AppUser user = new AppUser();
        user.setUsername(dto.getUsername());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setRole(dto.getRole());
        user.setClient(client);
        user.setEnabled(true);
        AppUser saved = appUserRepository.save(user);

        auditLogService.log(AuditLogService.ENTITY_USER, saved.getId(), AuditActionEnum.CREATE,
                actor.getUsername(), "Fiók létrehozva, szerepkör: " + saved.getRole());
        return toDto(saved);
    }

    @Transactional
    public UserResponseDTO setEnabled(Long id, boolean enabled, AppUserPrincipal actor) {
        AppUser user = appUserRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(OwnStatusCodeEnum.USER_NOT_FOUND,
                        "A felhasználó nem található."));
        if (!enabled && user.getId().equals(actor.getId())) {
            throw new BadRequestException(OwnStatusCodeEnum.BAD_REQUEST, "A saját fiókodat nem tilthatod le.");
        }
        user.setEnabled(enabled);
        auditLogService.log(AuditLogService.ENTITY_USER, user.getId(),
                enabled ? AuditActionEnum.ACTIVATE : AuditActionEnum.DEACTIVATE,
                actor.getUsername(), enabled ? "Fiók engedélyezve" : "Fiók letiltva");
        return toDto(user);
    }

    private Client resolveClient(UserCreateDTO dto) {
        if (dto.getRole() != UserRoleEnum.CLIENT) {
            if (dto.getClientId() != null) {
                throw new BadRequestException(OwnStatusCodeEnum.BAD_REQUEST,
                        "Ügyfél csak CLIENT szerepkörű fiókhoz rendelhető.");
            }
            return null;
        }
        if (dto.getClientId() == null) {
            throw new BadRequestException(OwnStatusCodeEnum.BAD_REQUEST,
                    "CLIENT szerepkörű fiókhoz ügyfelet kell választani.");
        }
        if (appUserRepository.existsByClientId(dto.getClientId())) {
            throw new ConflictException(OwnStatusCodeEnum.CONFLICT, "Ehhez az ügyfélhez már tartozik fiók.");
        }
        return clientRepository.findByIdAndStatus(dto.getClientId(), ClientStatusEnum.ACTIVE)
                .orElseThrow(() -> new NotFoundException(OwnStatusCodeEnum.CLIENT_NOT_FOUND,
                        "Az ügyfél nem található."));
    }

    private static UserResponseDTO toDto(AppUser user) {
        return UserResponseDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .clientId(user.getClient() != null ? user.getClient().getId() : null)
                .clientName(user.getClient() != null ? user.getClient().getClientName() : null)
                .enabled(user.isEnabled())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
