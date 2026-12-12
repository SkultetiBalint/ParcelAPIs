package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exception.InvalidCredentialsException;
import org.example.models.dto.CurrentUserDTO;
import org.example.models.dto.LoginDTO;
import org.example.models.dto.LoginResponseDTO;
import org.example.models.entity.AppUser;
import org.example.models.repository.AppUserRepository;
import org.example.security.AppUserPrincipal;
import org.example.security.IssuedToken;
import org.example.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Bejelentkezés. Ismeretlen felhasználó, hibás jelszó és letiltott fiók esetén
 * ugyanaz a válasz, és a válaszidő is közel azonos (dummy hash ellenőrzés),
 * így a felhasználónevek nem deríthetők fel.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    /** Egy soha nem használt jelszó BCrypt hash-e, csak az időzítés kiegyenlítésére. */
    private static final String DUMMY_HASH = "$2a$10$d0OgIecjgadc/GPp0TILCuVnz..iNx2knZACU8dl0nn1Ck4w0tB4a";

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional(readOnly = true)
    public LoginResponseDTO login(LoginDTO dto) {
        Optional<AppUser> user = appUserRepository.findByUsername(dto.getUsername().trim());
        String hash = user.map(AppUser::getPasswordHash).orElse(DUMMY_HASH);
        boolean passwordMatches = passwordEncoder.matches(dto.getPassword(), hash);

        if (user.isEmpty() || !passwordMatches || !user.get().isEnabled()) {
            log.info("Sikertelen bejelentkezési kísérlet");
            throw new InvalidCredentialsException();
        }

        AppUser appUser = user.get();
        IssuedToken token = jwtService.issue(appUser.getUsername(), appUser.getRole());
        log.info("Sikeres bejelentkezés (userId={})", appUser.getId());
        return LoginResponseDTO.builder()
                .token(token.token())
                .tokenType("Bearer")
                .expiresAt(token.expiresAt())
                .username(appUser.getUsername())
                .role(appUser.getRole().name())
                .clientId(appUser.getClient() != null ? appUser.getClient().getId() : null)
                .build();
    }

    public CurrentUserDTO currentUser(AppUserPrincipal principal) {
        return CurrentUserDTO.builder()
                .username(principal.getUsername())
                .role(principal.getRole().name())
                .clientId(principal.getClientId())
                .clientName(principal.getClientName())
                .build();
    }
}
