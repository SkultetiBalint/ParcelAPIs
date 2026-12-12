# Képességtérkép

| Képesség | Kategória | Bizonyíték | Teszt | Státusz |
|---|---|---|---|---|
| Csomag rögzítése és szállítási állapot követése | Value | [S04 képernyő](../ux/screenshots/S04_csomagok_desktop.png), [api.md](../03_design/api.md#csomagok) | `ParcelLifecycleIT`, `ParcelServiceTest`, `e2e/app.spec.ts` | Done |
| Kiszállítás automatába kapacitás-ellenőrzéssel | Value | [S05 képernyő](../ux/screenshots/S05_kiszallitas_modal_desktop.png) | `CapacityIT`, `ParcelServiceTest.DeliverToApm` | Done |
| Átvétel átvételi kóddal (ügyfél és munkatárs) | Value | [S06 képernyő](../ux/screenshots/S06_ugyfel_atveteli_kod_desktop.png) | `ParcelLifecycleIT.happyPath…`, `ParcelScopingIT`, `e2e/app.spec.ts` | Done |
| Automatikus lejárat és visszaküldés | Value | [error_handling.md](../03_design/error_handling.md) (2007), `ParcelExpiryJob` | `ParcelExpiryIT`, `ParcelExpiryServiceTest` | Done |
| Értesítések az életciklus eseményeiről | Value | [S09 képernyő](../ux/screenshots/S09_ertesitesek_desktop.png) | `ParcelLifecycleIT` (értesítés-ellenőrzés), `NotificationServiceTest` | Done (alkalmazáson belül; e-mail: Planned) |
| Forgalmi áttekintés és kimutatások | Value | [S03 képernyő](../ux/screenshots/S03_attekintes_desktop.png) | `DashboardServiceTest`, `other-pages.spec.ts` | Done |
| Bejelentkezés, szerepkörök és adatszűkítés | Productization | [api.md jogosultsági mátrix](../03_design/api.md#jogosultsági-mátrix), [ADR-0002](../02_architecture/adr/0002-jwt-stateless-authentication.md) | `SecurityIT`, `AuthIT`, `ParcelScopingIT`, `JwtServiceTest` | Done |
| Visszaélés elleni védelem (bejelentkezési korlát, méretkorlát) | Productization | [threat_model.md](../05_security_ops/threat_model.md) | `LoginRateLimiterTest`, `AuthIT.tooManyAttempts…`, `GatewayProxyTest.tooLargeBody…` | Done |
| Egységes hibakezelés, érthető hibaüzenetek | Productization | [error_handling.md](../03_design/error_handling.md) | `GlobalExceptionHandlerTest`, `ContractIT.errorResponseHasStableShape`, `error.util.spec.ts` | Done |
| Naplózás, kérés-azonosító, health és metrikák | Productization | [observability.md](../05_security_ops/observability.md) | `ActuatorIT`, `RequestIdFilterTest`, `GatewayBackendDownTest` | Done |
| Sémamigráció és mentés | Productization | [data_model.md](../03_design/data_model.md), `scripts/backup-db.sh` | `FlywayMigrationIT`, `restore-ci.yml` (mentés → adatvesztés → visszaállítás → füstteszt) | Done |
| CI/CD minőségkapuk és reprodukálható telepítés | Productization | `.github/workflows/`, [deploy_runbook.md](../05_security_ops/deploy_runbook.md) | `system-ci.yml` (compose + füstteszt + Trivy): [zöld futás](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48983287581) | Done |
| Akadálymentesség (WCAG 2.1 AA alapok) | Productization | [ux/screens.md](../ux/screens.md) a11y oszlop | `e2e/app.spec.ts` (axe-core), ESLint template-a11y | Done (minden oldal és a kiszállítás ablak automatikusan; valódi képernyőolvasós próba nem volt) |

## Mérhető jellemzők képességenként

| Képesség | Metrika | Forrás |
|---|---|---|
| Kiszállítás | elutasított kiszállítások aránya (2003-as hibák / összes kiszállítás) | `http_server_requests` + audit |
| Átvétel | határidőn belüli átvétel aránya (North Star) | audit: `PICKUP` vs. `EXPIRE` |
| Bejelentkezés | sikeres bejelentkezések aránya, 429-ek száma | napló („Sikertelen bejelentkezési kísérlet”), Prometheus |
