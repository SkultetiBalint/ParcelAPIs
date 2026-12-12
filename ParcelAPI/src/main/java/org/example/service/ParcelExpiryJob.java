package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Ütemezett feladat: percenként (konfigurálható) lejáratja a határidőn túli csomagokat.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class ParcelExpiryJob {

    private final ParcelExpiryService parcelExpiryService;

    @Scheduled(fixedDelayString = "${app.parcel.expiry-check-interval-ms:60000}",
            initialDelayString = "${app.parcel.expiry-check-interval-ms:60000}")
    public void expireOverdueParcels() {
        int expired = parcelExpiryService.expireOverdueParcels();
        if (expired > 0) {
            log.info("Lejárt csomagok feldolgozva: {} db", expired);
        }
    }
}
