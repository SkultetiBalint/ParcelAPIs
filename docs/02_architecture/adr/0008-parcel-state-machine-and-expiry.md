# ADR-0008 – Explicit csomag-állapotgép; ütemezett és kérésidejű lejárat

| Mező | Érték |
|---|---|
| Dátum | 2026-11-13 |
| Státusz | Elfogadva |
| Döntéshozó | Skulteti Bálint |

## Kontextus

Az állapotváltás korábban szabad szöveges státusszal, ellenőrzés nélkül történt (pl. átvett csomag
újra kiszállítható volt), a lejáratot pedig csak olvasáskor, mellékhatásként végezte a rendszer
(egy GET kérés módosította az adatot, és a rekesz nem szabadult fel).

## Döntés

- Az állapotok és a megengedett átmenetek egy helyen, a `ParcelStatusEnum`-ban:
  `REGISTERED → IN_TRANSIT | AT_DEPOT | READY_FOR_PICKUP`, `IN_TRANSIT → AT_DEPOT | READY_FOR_PICKUP`,
  `AT_DEPOT → READY_FOR_PICKUP`, `READY_FOR_PICKUP → PICKED_UP | EXPIRED`, `EXPIRED → RETURNED`;
  `PICKED_UP` és `RETURNED` végállapot. A felület ugyanezt a táblát tükrözi (`models.ts`), csak az
  aktuálisan megengedett műveletek gombjait mutatja.
- Lejárat: ütemezett feladat (`ParcelExpiryJob`, alapértelmezés percenként) jelöli lejártnak a
  határidőn túli csomagokat, felszabadítja a rekeszt, értesít és auditál. Ha egy átvételi kísérlet
  érkezik lejárt határidővel, a lejárat **külön tranzakcióban** azonnal mentődik, a kérés pedig 400-at (2007) kap.
- Átvételi határidő: beállítható (`PARCEL_PICKUP_WINDOW`, alapértelmezés 3 nap).

## Alternatívák

1. **Lejárat csak olvasáskor** (az eredeti) – nem kell ütemező, de GET kérés módosít adatot, és a nem
   olvasott csomag sosem jár le.
2. **Adatbázis-trigger / `pg_cron`** – nincs alkalmazáskód, de az értesítés és az audit logika kettéválna.
3. **Állapotgép-könyvtár (Spring Statemachine)** – túl nagy egy 7 állapotú, lineáris folyamathoz.

## Következmények

- \+ Szabálytalan átmenet nem lehetséges sem a felületről, sem közvetlen API-hívással.
- \+ A lejárat determinisztikus és tesztelhető (injektált `Clock`).
- − Több backend-példány esetén az ütemezett feladat mindegyikben futna; a művelet idempotens
  (csak `READY_FOR_PICKUP` és lejárt csomagot érint), skálázáskor ShedLock javasolt.

## Ellenőrzés

`ParcelStatusEnumTest` (18 átmenet + végállapotok), `ParcelExpiryServiceTest`, `ParcelExpiryIT`
(ütemezett lejárat és a kérésidejű lejárat mentődése a 400-as válasz ellenére),
`parcels-page.component.spec.ts` (állapotonként a megjelenő műveletek).
