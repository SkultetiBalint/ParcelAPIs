# ParcelAPI – csomagautomata-kezelő rendszer

[![backend-ci](https://github.com/SkultetiBalint/ParcelAPIs/actions/workflows/backend-ci.yml/badge.svg)](https://github.com/SkultetiBalint/ParcelAPIs/actions/workflows/backend-ci.yml) [![frontend-ci](https://github.com/SkultetiBalint/ParcelAPIs/actions/workflows/frontend-ci.yml/badge.svg)](https://github.com/SkultetiBalint/ParcelAPIs/actions/workflows/frontend-ci.yml) [![system-ci](https://github.com/SkultetiBalint/ParcelAPIs/actions/workflows/system-ci.yml/badge.svg)](https://github.com/SkultetiBalint/ParcelAPIs/actions/workflows/system-ci.yml)

Webes rendszer csomagautomata-hálózatot üzemeltető cégeknek: az operátorok egy helyen követik a
csomagok útját és az automaták telítettségét, a címzett ügyfelek pedig a saját csomagjukat és az
átvételi kódjukat látják. Három szerepkör: **adminisztrátor**, **operátor**, **ügyfél**.

Fő képességek:

- csomag rögzítése és szállítási állapotának követése, nyomkövetéssel és auditnaplóval;
- kiszállítás automatába kapacitás-ellenőrzéssel (a megtelt automata nem választható);
- átvétel átvételi kóddal, amelyet csak a címzett ügyfél láthat;
- automatikus lejárat a határidő után, a rekesz felszabadításával és visszaküldéssel;
- értesítések az életciklus eseményeiről, áttekintő számlálók, ügyfél-, automata- és fiókkezelés.

![Csomagkezelés](docs/ux/screenshots/S04_csomagok_desktop.png)

| Rész | Technológia | Feladat |
|---|---|---|
| `ParcelFrontend/` | Angular 22, Tailwind CSS, Caddy | felület; élesben a Caddy szolgálja ki és HTTPS-t ad |
| `ParcelAPIGateway/` | Spring Boot 3.5, Java 17 | egyetlen nyilvános API-belépési pont: továbbítás, időkorlát, méretkorlát |
| `ParcelAPI/` | Spring Boot 3.5, Java 17, PostgreSQL 16, Flyway | üzleti logika, hitelesítés (JWT), jogosultság, adatkezelés |
| `infra/terraform/` | Terraform, Hetzner Cloud | éles virtuális gép, tűzfal, mentés |

Architektúra: [C4 Context és Container](docs/02_architecture/c4_context_container.md) ·
teljes dokumentáció: [docs/00_index.md](docs/00_index.md)

**Beadott változat (szakdolgozat):** a `main` ág `v1.0.0` címkéje (tag); a hozzá tartozó commit-azonosító:
`git rev-list -n 1 v1.0.0`.
Az ágkezelés és a kiadás szabályai: [dor_dod.md](docs/process/dor_dod.md#ágkezelés-és-kiadás).

---

## Gyorsindítás (kb. 10 perc)

### Előfeltételek

| Eszköz | Verzió | Ellenőrzés |
|---|---|---|
| Docker Desktop (Windows, macOS) vagy Docker Engine + Compose plugin (Linux) | Docker 24+, Compose 2.24+ | `docker compose version` |
| Git | bármely | `git --version` |

Más nem kell: a Java-, Node- és adatbázis-függőségek a konténerekben épülnek. Szabad port: **8080**
(máshová: `WEB_PORT` a `.env`-ben).

### 1. Klónozás és konfiguráció

```bash
git clone https://github.com/SkultetiBalint/ParcelAPIs.git
cd ParcelAPIs
cp .env.example .env              # Windows PowerShell: Copy-Item .env.example .env
```

Töltsd ki a `.env` két üres titkát (a többi alapértéke jó a helyi futtatáshoz):

| Változó | Mit írj bele | Generálás |
|---|---|---|
| `POSTGRES_PASSWORD` | erős jelszó | `openssl rand -base64 24` |
| `SECURITY_JWT_SECRET` | legalább 32 karakteres véletlen kulcs | `openssl rand -base64 48` |

Windows PowerShellben `openssl` nélkül:
`[Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }))`

### 2. Indítás

```bash
docker compose up -d --build --wait
```

Az első build 5–8 perc (Maven- és npm-letöltés), utána fél perc. A `--wait` addig vár, amíg minden
szolgáltatás egészséges. Ellenőrzés:

```bash
docker compose ps                 # db, parcel-api, gateway, web: mind "healthy"
./scripts/smoke.sh http://localhost:8080      # 15 ellenőrzés, a végén: "15 sikeres, 0 hibás"
```

(A `smoke.sh` bash-szkript; Windowson Git Bash-ből vagy WSL-ből futtasd.)

### 3. Kipróbálás – 1 perces demó

Nyisd meg: **http://localhost:8080**

| Felhasználó | Jelszó | Szerepkör |
|---|---|---|
| `operator` | `Operator123!` | operátor |
| `admin` | `Admin123!` | adminisztrátor |
| `anna` | `Client123!` | ügyfél (Nagy Anna) |
| `bela` | `Client123!` | ügyfél (Kovács Béla) |

Ezek a fiókok **csak a `demo` profilban** léteznek (`SPRING_PROFILES_ACTIVE=demo`, ez az alapérték).
Éles indításnál nincsenek demó adatok és fiókok – lásd lent.

1. Lépj be `operator`-ként → **Csomagok** → **Új csomag** (pl. `PCL-TESZT1`, feladó Kovács Béla,
   címzett Nagy Anna, automata APM-BP01).
2. **Úton van** → **Telephelyre érkezett** → **Kiszállítás automatába**: a csomag „Átvehető”.
3. Privát ablakban lépj be `anna`-ként → a csomag → **Átvételi kód megjelenítése** → **Átvétel az automatánál**.

A 10 perces, teljes bemutató: [docs/06_release/demo_script.md](docs/06_release/demo_script.md).

A gyorsindítás lépéseit (`.env` a mintából, `docker compose up --build --wait`, füstteszt) a
[`system-ci`](.github/workflows/system-ci.yml) minden változtatásnál egy tiszta gépen végigfuttatja;
utolsó zöld futás a `main` ágon: [system-ci, 2026-12-14](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526342). A futás kimenete (állapot és health):

```text
$ docker compose ps --format '{{.Service}}: {{.Status}}'
db: Up 38 seconds (healthy)
gateway: Up 22 seconds (healthy)
parcel-api: Up 32 seconds (healthy)
web: Up 16 seconds (healthy)
$ docker compose exec web wget -qO- http://gateway:8082/actuator/health/readiness
{"status":"UP"}
```

### Leállítás

```bash
docker compose down               # az adatok megmaradnak (db-data kötet)
docker compose down -v            # az adatbázist is törli (tiszta újrakezdés)
```

---

## Tesztek

A konténer nélküli futtatáshoz kell: **JDK 17** (a `JAVA_HOME` erre mutasson), **Node.js 22.12+**, és a backend
integrációs tesztjeihez **futó Docker** (a Testcontainers ideiglenes PostgreSQL-konténert indít).

| Mit | Parancs | Hol fut még |
|---|---|---|
| Backend unit + integráció (Testcontainers, Docker kell) + lefedettség | `cd ParcelAPI && ./mvnw verify` | `backend-ci.yml` |
| Gateway | `cd ParcelAPIGateway && ./mvnw verify` | `backend-ci.yml` |
| Frontend unit + lefedettség | `cd ParcelFrontend && npm ci && npm run test:coverage` | `frontend-ci.yml` |
| Frontend lint | `npm run lint` | `frontend-ci.yml` |
| Frontend E2E + akadálymentesség | `npm run e2e:install` (egyszer), `npm run e2e` | `frontend-ci.yml` |
| Teljes rendszer (füstteszt) | `./scripts/smoke.sh http://localhost:8080` | `system-ci.yml` |
| Terheléses mérés (k6, 50 felhasználó, 3 perc) | `k6 run -e BASE_URL=http://localhost:8080 scripts/load-test.js` | `perf-ci.yml` (kézzel indítható) |
| Mentés és visszaállítás próbája | `scripts/backup-db.sh`, majd `scripts/restore-db.sh <mentés>` | `restore-ci.yml` (kézzel indítható) |

Windowson `./mvnw` helyett `mvnw.cmd`. A tesztstratégia és az utolsó eredmények:
[test_strategy.md](docs/04_quality/test_strategy.md), [test_report.md](docs/04_quality/test_report.md).

## Konfiguráció

Minden beállítás környezeti változóból jön; a minta a [`.env.example`](.env.example). A `.env` soha
nem kerülhet verziókezelésbe (a `.gitignore` kizárja).

| Változó | Alapérték | Jelentés |
|---|---|---|
| `POSTGRES_DB`, `POSTGRES_USER` | `parcelapi`, `parcel_user` | adatbázis neve, felhasználója |
| `POSTGRES_PASSWORD` | – (kötelező) | adatbázis-jelszó |
| `SECURITY_JWT_SECRET` | – (kötelező, ≥ 32 karakter) | a tokenek aláíró kulcsa |
| `SECURITY_JWT_EXPIRATION` | `PT1H` | token élettartam (ISO-8601) |
| `SPRING_PROFILES_ACTIVE` | `demo` | `demo`: demó adatok és fiókok; `prod`: üres rendszer |
| `APP_BOOTSTRAP_ADMIN_USERNAME`, `…_PASSWORD` | üres | az első admin (csak ha még nincs felhasználó; jelszó ≥ 12 karakter) |
| `PARCEL_PICKUP_WINDOW` | `P3D` | átvételi határidő az automatába helyezéstől |
| `WEB_PORT` | `8080` | helyi port a felülethez |
| `DOMAIN_NAME` | üres | éles domain (a Caddy erre kér HTTPS-tanúsítványt) |
| `LOG_FORMAT` | `logstash` | `logstash`: JSON napló; üres: olvasható szöveg |

További, ritkán állított változók (a `.env`-ben megadhatók, a `compose.yaml` továbbadja őket):

| Változó | Alapérték | Jelentés |
|---|---|---|
| `LOGIN_RATE_LIMIT_MAX_ATTEMPTS`, `LOGIN_RATE_LIMIT_WINDOW` | `10`, `PT1M` | bejelentkezési kísérletek IP-címenként és időablakonként |
| `PARCEL_EXPIRY_CHECK_INTERVAL_MS` | `60000` | a lejárt csomagok ellenőrzésének gyakorisága |
| `GATEWAY_CONNECT_TIMEOUT`, `GATEWAY_READ_TIMEOUT` | `PT2S`, `PT15S` | a gateway időkorlátai (502, illetve 504) |
| `GATEWAY_MAX_BODY_SIZE` | `1MB` | a kéréstörzs legnagyobb mérete a gatewayben (413); a webszerver (Caddy) is 1 MB-ra korlátoz |

## Éles üzem

```bash
# .env: SPRING_PROFILES_ACTIVE=prod, DOMAIN_NAME=…, APP_BOOTSTRAP_ADMIN_* kitöltve
docker compose -f compose.yaml -f compose.prod.yaml up -d --build --wait
```

Infrastruktúra (Hetzner, Terraform), telepítés, visszaállás (rollback), mentés és visszatöltés,
incidenskezelés: [docs/05_security_ops/deploy_runbook.md](docs/05_security_ops/deploy_runbook.md).

## Fejlesztés (konténer nélkül)

| Lépés | Parancs | Cím |
|---|---|---|
| 1. adatbázis | `docker compose -f ParcelAPI/compose.yaml --env-file .env up -d` | `localhost:5432` |
| 2. backend (`dev` profil: demó adatok, olvasható napló, a `.env`-et maga olvassa) | `cd ParcelAPI && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` | `http://localhost:8081`, API-leírás: `/swagger-ui.html` |
| 3. gateway | `cd ParcelAPIGateway && ./mvnw spring-boot:run` | `http://localhost:8082` |
| 4. felület (Node.js 22.12+) | `cd ParcelFrontend && npm ci && npm start` | `http://localhost:4200` |

## Hibaelhárítás

| Tünet | Ok és megoldás |
|---|---|
| `required variable POSTGRES_PASSWORD is missing` vagy `SECURITY_JWT_SECRET` | nincs `.env`, vagy üres benne az érték → 1. lépés |
| `Bind for 0.0.0.0:8080 failed: port is already allocated` | a 8080-as port foglalt → `.env`-ben `WEB_PORT=8090`, majd `http://localhost:8090` |
| `parcel-api` nem lesz `healthy`, a naplóban `password authentication failed` | a `db-data` kötet egy korábbi jelszóval jött létre → `docker compose down -v`, majd újraindítás (az adatok törlődnek) |
| `parcel-api` naplójában `A SECURITY_JWT_SECRET hossza legalább 32 bájt legyen` | túl rövid kulcs → hosszabb (`openssl rand -base64 48`), majd `docker compose up -d` |
| A felület betölt, de belépéskor „A szolgáltatás átmenetileg nem érhető el” | a backend még indul vagy leállt → `docker compose ps`, `docker compose logs --tail 100 parcel-api` |
| Belépéskor (vagy bármely mentéskor) „Nincs jogosultságod ehhez a művelethez.” | a böngészőben megnyitott cím nincs a gateway engedélyezett originjei között (alapból `http://localhost:8080` és `http://127.0.0.1:8080`) → a `compose.yaml`-ban a `GATEWAY_ALLOWED_ORIGINS`-hoz add hozzá, majd `docker compose up -d` |
| A demó fiókokkal nem lehet belépni | nem `demo` profilban fut → `.env`: `SPRING_PROFILES_ACTIVE=demo`, majd `docker compose down -v && docker compose up -d --build --wait` |
| Windowson `./mvnw: Permission denied` vagy `bad interpreter` | PowerShellben `mvnw.cmd verify`; Git Bash-ben `sh mvnw verify` |
| A build közben `npm ci` vagy Maven letöltési hiba | hálózati vagy proxyprobléma → újrapróbálás; céges proxy mögött a Docker Desktop proxybeállítása |
| Lassú első indítás | az első build letölti a függőségeket; a következő indítások gyorsak |
| `mvnw verify`: `UnsupportedClassVersionError … class file version 55.0 … up to 52.0` | a Maven Java 8-cal fut → `JAVA_HOME` egy JDK 17-re (cmd: `set "JAVA_HOME=C:\…\jdk-17"` és `set "PATH=%JAVA_HOME%\bin;%PATH%"`) |
| Integrációs tesztek: `Could not find a valid Docker environment` | nem fut a Docker Desktop → indítsd el, várd meg az „Engine running” állapotot, majd futtasd újra |

Naplók és állapot: `docker compose logs -f parcel-api gateway`; egészség:
`docker compose exec web wget -qO- http://parcel-api:8081/actuator/health/readiness`.
Minden hibaválaszban van `requestId`, amellyel a napló visszakereshető
([observability.md](docs/05_security_ops/observability.md)).

## A repó szerkezete

```
ParcelAPI/            backend (forrás, tesztek, Flyway migrációk, Dockerfile)
ParcelAPIGateway/     gateway
ParcelFrontend/       felület (Angular), E2E tesztek, Caddyfile
compose.yaml          teljes rendszer helyben; compose.prod.yaml: éles kiegészítés
infra/terraform/      éles infrastruktúra
scripts/              füstteszt, mentés és visszaállítás, terheléses teszt
docs/                 dokumentáció (index: docs/00_index.md)
wireframes/           a fejlesztés elején készült vázlatok
.github/              CI/CD munkafolyamatok, Dependabot
```

## Licenc

A projekthez még nem tartozik nyílt forráskódú licenc (`LICENSE` fájl), így minden jog a szerzőé.
A felhasznált külső komponensek licencei: [privacy_licensing.md](docs/05_security_ops/privacy_licensing.md).
