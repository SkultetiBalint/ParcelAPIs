package org.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * A rendszer egyetlen kívülről elérhető API-belépési pontja. A {@code /gateway-api/v1/**}
 * kéréseket változtatás nélkül továbbítja a ParcelAPI {@code /api/v1/**} végpontjaira;
 * hitelesítés és jogosultság-ellenőrzés a ParcelAPI-ban történik.
 * (A beépített memóriabeli felhasználó kikapcsolva: a gatewaynek nincs saját fiókja.)
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class ParcelAPIGateway {

    public static void main(String[] args) {
        SpringApplication.run(ParcelAPIGateway.class, args);
    }
}
