package org.example.security;

import lombok.RequiredArgsConstructor;
import org.example.models.repository.AppUserRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Felhasználó betöltése az adatbázisból. A bean létezése egyben kikapcsolja a
 * Spring Boot által generált alapértelmezett felhasználót és jelszót.
 */
@Service
@RequiredArgsConstructor
public class AppUserDetailsService implements UserDetailsService {

    private final AppUserRepository appUserRepository;

    @Override
    @Transactional(readOnly = true)
    public AppUserPrincipal loadUserByUsername(String username) {
        return appUserRepository.findByUsername(username)
                .map(AppUserPrincipal::from)
                .orElseThrow(() -> new UsernameNotFoundException("Ismeretlen felhasználó"));
    }
}
