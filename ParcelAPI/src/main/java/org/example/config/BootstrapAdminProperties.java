package org.example.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Első indításkor létrehozandó admin fiók. Csak akkor használt, ha még egyetlen
 * felhasználó sincs az adatbázisban és mindkét érték meg van adva.
 */
@ConfigurationProperties(prefix = "app.bootstrap-admin")
public record BootstrapAdminProperties(String username, String password) {

    public boolean isConfigured() {
        return username != null && !username.isBlank() && password != null && !password.isBlank();
    }
}
