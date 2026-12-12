# Változásnapló

A formátum a [Keep a Changelog](https://keepachangelog.com/hu/1.1.0/) ajánlását, a verziózás a
[szemantikus verziózást](https://semver.org/lang/hu/) követi.

## [Unreleased] – a v1.0.0 kiadás tartalma

A kiadáskor ez a fejléc `## [1.0.0] – ÉÉÉÉ-HH-NN` lesz, és a commit `v1.0.0` címkét kap
([dor_dod.md](docs/process/dor_dod.md#ágkezelés-és-kiadás)).

### Hozzáadva
- Bejelentkezési fiókok adatbázisban (BCrypt), első admin környezeti változókból; felhasználókezelés az admin felületen.
- Ügyfél szerepkör: saját csomagok, átvételi kód lekérése, önkiszolgáló átvétel, saját értesítések.
- Csomag-állapotgép, szállítási állapotok (`IN_TRANSIT`, `AT_DEPOT`), visszaküldés, csomag szerkesztése és törlése (REGISTERED).
- Ütemezett lejárat a rekesz felszabadításával és értesítéssel.
- Bejelentkezési korlát (429), kérés-azonosító, strukturált napló, Actuator health/info/prometheus.
- Flyway migrációk, demó adat külön profilban, adatbázis-szintű integritási szabályok, optimista zárolás.
- Általános továbbító gateway időkorláttal, méretkorláttal, readiness-ellenőrzéssel.
- Teljes rendszer egy `docker compose` paranccsal; Caddy reverse proxy automatikus HTTPS-sel; napi mentés.
- Tesztek: backend unit + integráció (Testcontainers) + contract, gateway, frontend unit (Vitest) és E2E (Playwright + axe).
- CI: backend, frontend, rendszerteszt + Trivy, Terraform; terheléses mérés (k6) és mentés-visszaállítási próba
  kézzel indítható munkafolyamatként; Dependabot.
- `scripts/restore-db.sh`: visszaállítás mentésből, a próbája a CI-ban.
- Dokumentáció a v1.2-es leadási csomag szerint (`docs/`); GUI/UX csomag (`docs/ux/`): pageflow, képernyőleltár (`screens.csv`), asztali és mobil képernyőképek állapotokkal, user journey-k, design rendszer, önértékelés, F1 videó.
- Felületi állapotok: betöltés közben helykitöltő (`aria-busy`), betöltési hibánál „Újrapróbálás” gomb; a képernyőképek reprodukálhatóan generálhatók (`npm run ux:screenshots`).
- Akadálymentesség: hibás mezőn `aria-invalid` és a mezőhöz kötött hibaüzenet, aláhúzott linkek, a mobilmenü Esc-re zár; axe-vizsgálat minden oldalon.

### Módosítva
- Spring Boot 3.0 → 3.5, Angular 19 → 22 (zoneless, signalok), saját tárolású betűkészlet és ikonok.
- API: minden végpont `/api/v1` alatt; a művelet végrehajtója a tokenből jön (`performedBy` paraméter megszűnt).
- Egységes hibaobjektum `requestId`-vel, belső részlet és beküldött érték nélkül; időpontok UTC-ben (`Z`).
- Az átvételi kód `SecureRandom`-mal készül, és nincs a csomaglistában.

### Eltávolítva
- Beégetett felhasználók és jelszavak, demó jelszavak a bejelentkezési oldalról.
- A gateway Feign-kliensei és duplikált DTO-i; a szerkeszthető nyomkövetési események (a nyomkövetés csak hozzáfűzhető).
- A repóban tárolt naplók, IDE-beállítások és kézzel készített tesztjelentések.

### Biztonság
- IDOR (idegen csomag/értesítés) javítva; jogosultság URL- és metódusszinten; letiltott fiók tokenje azonnal érvénytelen.
- CSP, HSTS és egyéb biztonsági fejlécek; SSH csak admin IP-ről (Terraform).
- Spring Boot 3.5.16 és PostgreSQL JDBC 42.7.15 a Trivy által jelzett magas kockázatú sérülékenységek miatt
  (CVE-2026-22731, CVE-2026-22733, CVE-2026-42198, CVE-2026-54291); a web-konténer nem root felhasználóval fut.

## [0.2.0] – 2026-05-04

Az első, a szakdolgozati konzultációra bemutatott változat (Spring Boot 3.0, Angular 19, Feign-alapú gateway).
