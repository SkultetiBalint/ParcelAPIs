package org.example.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.models.entity.AppUser;
import org.example.models.enums.UserRoleEnum;
import org.example.models.repository.AppUserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Éles telepítéskor nincs demo adat, ezért az első admin fiókot környezeti
 * változókból hozza létre (APP_BOOTSTRAP_ADMIN_USERNAME / _PASSWORD), de csak
 * akkor, ha az adatbázisban még egyetlen felhasználó sincs.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BootstrapAdminRunner implements ApplicationRunner {

    static final int MIN_PASSWORD_LENGTH = 12;

    private final BootstrapAdminProperties properties;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.isConfigured() || appUserRepository.count() > 0) {
            return;
        }
        if (properties.password().length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException("Az APP_BOOTSTRAP_ADMIN_PASSWORD legalább "
                    + MIN_PASSWORD_LENGTH + " karakter legyen");
        }
        AppUser admin = new AppUser();
        admin.setUsername(properties.username());
        admin.setPasswordHash(passwordEncoder.encode(properties.password()));
        admin.setRole(UserRoleEnum.ADMIN);
        admin.setEnabled(true);
        appUserRepository.save(admin);
        log.info("Kezdeti admin fiók létrehozva (username={})", properties.username());
    }
}
