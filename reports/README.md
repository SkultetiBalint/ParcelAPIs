# Tesztjelentések

Ez a mappa a backend tesztek és coverage jelentéseinek **aggregált**,
review-barát változatát tartalmazza. A tényleges, friss kimenet a
`ParcelAPI/target/surefire-reports/` (JUnit) és `ParcelAPI/target/site/jacoco/`
(JaCoCo) mappákban él.

## Frissítés

```powershell
cd C:\Users\PC\Desktop\Szakdoga\ParcelAPI\ParcelAPI
mvn clean verify
```

Ez lefuttatja a teszteket és generálja a JaCoCo riportot. A friss adatok:

- **JUnit XML-ek**: `target/surefire-reports/TEST-org.example.*.xml`
- **JaCoCo XML**: `target/site/jacoco/jacoco.xml`
- **JaCoCo HTML** (böngészőben olvasható): `target/site/jacoco/index.html`

## Aggregálás a `reports/` mappába

Az itt található két fájl (`junit.xml`, `coverage.xml`) az utolsó verifikált
futás összegzése. Frissítés Linux/Mac alatt például:

```bash
# JUnit aggregálás
( echo '<?xml version="1.0" encoding="UTF-8"?>' ; \
  echo '<testsuites>' ; \
  for f in target/surefire-reports/TEST-*.xml ; do \
    sed -n '/<testsuite/,/<\/testsuite>/p' "$f" ; \
  done ; \
  echo '</testsuites>' ) > ../reports/junit.xml

# Coverage másolás
cp target/site/jacoco/jacoco.xml ../reports/coverage.xml
```

PowerShell alatt egy kis script (`scripts/aggregate-reports.ps1`) is megírható;
a szakdolgozat szempontjából elegendő manuálisan frissíteni a védés előtt.

## Aktuális metrikák (utolsó futás)

| Mutató | Érték | Cél (NFR-3) |
|---|---|---|
| Tesztek száma | 35 | ≥ 5 |
| Sikeres | 35 | 100% |
| Sikertelen / hibás | 0 | 0 |
| Line coverage (összes) | 68.4% | ≥ 60% |
| Branch coverage (összes) | 59.1% | — |
| Service réteg line coverage | 78.2% | ≥ 60% |
| Mapper réteg line coverage | 88.2% | — |

## Tesztek elosztása rétegenként

| Csomag | Osztály | Tesztszám |
|---|---|---|
| `service` | `ParcelServiceTest` | 12 |
| `service` | `ApmServiceTest` | 3 |
| `service` | `DashboardServiceTest` | 1 |
| `controller` | `ParcelControllerTest` | 4 |
| `controller` | `ClientControllerTest` | 5 |
| `controller` | `EventControllerTest` | 5 |
| `controller` | `TrackingControllerTest` | 3 |
| `exception` | `GlobalExceptionHandlerTest` | 2 |
| **Összes** | | **35** |

## NFR megfelelőség

A `docs/spec/product_spec_v0.2.md` NFR-3 előírása szerint a service réteg line
coverage célja **≥ 60%**. Az aktuális érték (78.2%) ezt **18 ponttal túlteljesíti**.

A JaCoCo plugin a `pom.xml`-ben **fail-build szabállyal** is be van állítva
(`<minimum>0.50</minimum>` BUNDLE-szinten), így ha a coverage a `mvn verify`
során 50% alá esne, a build hibára futna — ez a vakfoltok ellen nyújt védelmet.

## Hiba- és üres állapot tesztek

A 2.4 elvárás szerint legalább 1 hiba- és 1 üres állapot tesztet kell
fednünk:

- **Hiba út**: `ParcelServiceTest.pickupParcel_wrongCode_throws` — érvénytelen
  pickup kódra `BadRequestException` (400) jön
- **Hiba út**: `EventControllerTest.createEvent_validationError` — üres DTO-ra
  400 Bad Request a mezőszintű validáció miatt
- **Üres állapot**: `ApmServiceTest.getAllApms_returnsMappedList` üres
  repository-val tesztelhető (`findAll() == []`)
- **Üres állapot**: `ParcelControllerTest.getAllParcels_ok` — `service.getAllParcels()`
  üres listát ad vissza, a controller 200 OK-kal `[]`-t küld
