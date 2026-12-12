# Tesztstratégia

## Tesztpiramis

| Szint | Mit véd | Eszköz | Hol | Darab (teszteset) |
|---|---|---|---|---|
| Egység (unit) | üzleti szabályok tisztán: állapotgép, kapacitás, kód, lejárat, jogosultság-szűkítés, JWT, korlát, hibaleképezés; frontend logika és komponensek | JUnit 5 + Mockito + AssertJ; Vitest + Angular TestBed (jsdom) | `ParcelAPI/src/test/.../{service,security,web,exception,models}`, `ParcelAPIGateway/src/test`, `ParcelFrontend/src/**/*.spec.ts` | backend 97 metódus (paraméterezve 114 eset), gateway 14, frontend 101 |
| Integráció | a teljes Spring kontextus + szűrőlánc + valódi PostgreSQL (migrált séma): hitelesítés, szerepkörök, adatszűkítés, életciklus, lejárat, kapacitás, migráció | Spring Boot Test + MockMvc + Testcontainers | `ParcelAPI/src/test/.../it/*IT.java` | 39 metódus (paraméterezve 65 eset) |
| Contract | a dokumentált API és a valós OpenAPI egyezése; a hibaobjektum szerkezete; a kliens hívásai | MockMvc + `/v3/api-docs`; Vitest | `ContractIT`, `api.service.spec.ts` | 2 + 30 |
| E2E (UI) | a fő user flow-k böngészőben, akadálymentesség | Playwright + axe-core, állapottartó API-álszerver | `ParcelFrontend/e2e` | 14 (4 flow, 10 axe) |
| Rendszer (füst) | a négy konténer együtt, valódi hálózaton | `scripts/smoke.sh` | `system-ci.yml` | 15 ellenőrzés |

Összesen több mint 300 automata teszteset; a követelmény (30, ebből 18 unit, 6 integrációs, 6
E2E/contract) mindegyik kategóriában többszörösen teljesül. A futási eredmény: [test_report.md](test_report.md).

## Melyik szint mit tesztel – és miért

- **Unit:** minden, ami döntést hoz adatbázis nélkül. Az idő injektált (`Clock`), így a határidők
  determinisztikusak. A mapper valódi (MapStruct generált kód), hogy a tesztek a válaszobjektum tartalmát (pl.
  az átvételi kód hiányát) is ellenőrizzék.
- **Integráció:** amit csak a valódi környezet bizonyít: Spring Security szabályok sorrendje (403 a
  validáció előtt), `@PreAuthorize`, tranzakciók (`REQUIRES_NEW` lejárat), Flyway séma + CHECK
  megszorítások, JPQL lekérdezések, JSON-szerializáció.
- **E2E:** a két legkritikusabb flow: (1) operátor: rögzítés → szállítás → kiszállítás → átvétel,
  hibás kóddal és megtelt automatával együtt; (2) ügyfél: bejelentkezés → saját csomag → átvételi kód.
  Plusz: lejárt munkamenet, szerepkör-védelem, akadálymentesség (axe, WCAG 2 A/AA) minden oldalon és a
  kiszállítás ablakon. A dokumentáció képernyőképeit külön konfiguráció állítja elő ugyanezzel az
  álszerverrel (`npm run ux:screenshots`, [docs/ux](../ux/README.md)).

## Mock / stub stratégia

| Hol | Mi a helyettesített rész | Miért |
|---|---|---|
| Backend unit | repository-k és társ-service-ek Mockitóval | gyors, a szabály izolált |
| Backend integráció | **semmit** (valódi PostgreSQL konténer); `TEST_DB_URL`-lel meglévő adatbázis is használható | a DB-függő hibák csak így derülnek ki |
| Gateway | a backendet egy tesztben indított valódi HTTP-szerver (JDK `HttpServer`) | valódi HTTP: fejlécek, időkorlát, PATCH |
| Frontend unit | `HttpTestingController`, `AuthService`-csonk | determinisztikus, böngésző nélkül |
| E2E | a `/gateway-api` hívásokat a böngészőben az `e2e/mock-api.ts` állapottartó álszervere szolgálja ki a dokumentált szerződés szerint | backend nélkül, stabilan fut; a valódi láncot a füstteszt fedi |

Tesztadat: az integrációs tesztek közös adatbázist használnak, ezért **minden teszt saját, egyedi
adatot hoz létre** (véletlen csomagszám, saját automata); a demó adatokat csak olvassák. Nincs
tesztek közötti sorrendfüggés.

## Minőségkapuk a CI-ban

| Kapu | Eszköz | Workflow |
|---|---|---|
| Lint | Checkstyle (backend, gateway), ESLint + angular-eslint sablon-a11y (frontend) | backend-ci, frontend-ci |
| Tesztek | `mvnw verify` (unit + IT), `npm run test:coverage`, `npm run e2e` | backend-ci, frontend-ci |
| Lefedettség | JaCoCo: backend ≥ 70%, gateway ≥ 80% sor; Vitest: frontend ≥ 70% sor és utasítás | backend-ci, frontend-ci |
| Build | Angular éles build költségvetéssel (kezdő csomag: 450 kB felett figyelmeztetés, 500 kB felett hiba) | frontend-ci |
| Rendszer | `docker compose up --build --wait` + `scripts/smoke.sh` | system-ci |
| Biztonság | Trivy: függőségek, konfiguráció (Dockerfile, compose, Terraform), titkok | system-ci |
| IaC | `terraform fmt -check`, `terraform validate` | terraform |
| Teljesítmény | k6: 50 virtuális felhasználó, 3 perc; a csomaglista p95-e < 300 ms, hibaarány < 1% (kézzel indítva és a forgatókönyv változásakor) | perf-ci |
| Mentés és visszaállítás | `scripts/backup-db.sh` → minden tábla kiürítése → `scripts/restore-db.sh` → táblánkénti sorszám-összevetés → füstteszt (kézzel indítva és a szkriptek változásakor) | restore-ci |

## Futtatás

```bash
# Backend (Docker kell a Testcontainershez)
cd ParcelAPI && ./mvnw verify                 # unit + integráció + Checkstyle + JaCoCo
./mvnw test                                   # csak unit
TEST_DB_URL=jdbc:postgresql://localhost:5432/parcelapi_test TEST_DB_USER=… TEST_DB_PASSWORD=… ./mvnw verify   # Docker nélkül

# Gateway
cd ParcelAPIGateway && ./mvnw verify

# Frontend
cd ParcelFrontend && npm ci
npm run lint && npm run test:coverage && npm run build
npx playwright install chromium && npm run e2e

# Teljes rendszer
docker compose up -d --build --wait && ./scripts/smoke.sh http://localhost:8080
```

## Flaky tesztek kezelése

- Időfüggés: mindenhol injektált óra vagy relatív idő (a lejárat-tesztek a határidőt az
  adatbázisban a kiszállítás idejéhez képest állítják).
- Aszinkron frontend-tesztek: `settle()` segédfüggvény (függő promise-ok + `whenStable`), nem fix várakozás.
- E2E: Playwright automatikus várakozás, CI-ban egy újrapróbálás (`retries: 1`); ha egy teszt csak
  újrapróbálással megy át, a jelentésben „flaky”-ként látszik, és hibajegyet kap.
