package org.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.models.entity.Apm;
import org.example.models.entity.Parcel;
import org.example.models.enums.AuditActionEnum;
import org.example.models.enums.NotificationTypeEnum;
import org.example.models.enums.ParcelStatusEnum;
import org.example.models.enums.TrackingEventTypeEnum;
import org.example.models.repository.ParcelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * A lejárt átvételi határidejű csomagok EXPIRED állapotba állítása.
 *
 * Külön bean, hogy a tranzakciós határok valóban érvényesüljenek
 * (önhívásnál a Spring proxy nem lép működésbe). Minden lejáratnál:
 * státuszváltás, az automata férőhelyének felszabadítása, nyomkövetési
 * esemény, értesítés a címzettnek és a feladónak, audit bejegyzés.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ParcelExpiryService {

    private final ParcelRepository parcelRepository;
    private final TrackingService trackingService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final Clock clock;

    /** Az ütemezett feladat hívja: az összes lejárt csomagot kezeli egy tranzakcióban. */
    @Transactional
    public int expireOverdueParcels() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Parcel> overdue = parcelRepository.findOverdueReadyForPickup(now);
        overdue.forEach(this::expire);
        return overdue.size();
    }

    /**
     * Egyetlen csomag lejáratása saját, új tranzakcióban. Az átvételi kísérlet
     * hívja, amikor lejárt határidőt észlel: a lejárat így akkor is mentődik,
     * ha a hívó tranzakció a hibaüzenet miatt visszagörgetődik.
     *
     * @return igaz, ha a csomag ténylegesen lejárt állapotba került
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean expireIfOverdue(Long parcelId) {
        LocalDateTime now = LocalDateTime.now(clock);
        return parcelRepository.findByIdAndDeletedFalse(parcelId)
                .filter(p -> p.getCurrentStatus() == ParcelStatusEnum.READY_FOR_PICKUP)
                .filter(p -> p.getPickupDeadline() != null && now.isAfter(p.getPickupDeadline()))
                .map(p -> {
                    expire(p);
                    return true;
                })
                .orElse(false);
    }

    private void expire(Parcel parcel) {
        Apm apm = parcel.getTargetApm();
        parcel.setCurrentStatus(ParcelStatusEnum.EXPIRED);
        apm.releaseSlot();

        trackingService.record(parcel, TrackingEventTypeEnum.EXPIRED,
                "Az átvételi határidő lejárt, a csomag visszaszállításra vár",
                AuditLogService.SYSTEM_ACTOR, apm);
        notificationService.createNotification(parcel.getReceiver(), parcel, NotificationTypeEnum.PICKUP_EXPIRED,
                "Lejárt az átvételi határidő",
                "A(z) " + parcel.getParcelNumber() + " csomag átvételi határideje lejárt. "
                        + "A csomag visszakerül a feladóhoz.");
        notificationService.createNotification(parcel.getSender(), parcel, NotificationTypeEnum.PICKUP_EXPIRED,
                "A címzett nem vette át a csomagot",
                "A(z) " + parcel.getParcelNumber() + " csomagot a címzett nem vette át a határidőig.");
        auditLogService.log(AuditLogService.ENTITY_PARCEL, parcel.getId(), AuditActionEnum.EXPIRE,
                AuditLogService.SYSTEM_ACTOR, "Átvételi határidő lejárt, automata férőhely felszabadítva");
        log.info("Csomag lejárt (parcelId={}, apmId={})", parcel.getId(), apm.getId());
    }
}
