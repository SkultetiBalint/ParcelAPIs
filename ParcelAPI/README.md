# ParcelAPI – backend

A rendszer üzleti logikája: csomagok, automaták, ügyfelek, értesítések, auditnapló, hitelesítés és
jogosultság. REST API a `/api/v1` alatt; kívülről csak a gatewayen keresztül érhető el.

A teljes rendszer leírása és indítása: a repó gyökerében lévő [`README.md`](../README.md).
API-leírás: [docs/03_design/api.md](../docs/03_design/api.md), futás közben `/swagger-ui.html`.

## Technológia

| Terület | Megoldás |
|---|---|
| Keretrendszer | Spring Boot 3.5, Java 17 |
| Adat | PostgreSQL 16, Spring Data JPA, Flyway migrációk (`db/migration`), demó adatok külön (`db/seed`, csak `demo`/`dev`/`test` profil) |
| Biztonság | Spring Security, JWT (HS256, jjwt), BCrypt jelszavak, szerepkörök URL- és metódusszinten, bejelentkezési korlát |
| Hibakezelés | egységes hibaobjektum saját hibakódokkal és `requestId`-vel ([error_handling.md](../docs/03_design/error_handling.md)) |
| Üzemeltetés | Actuator (`health`, `info`, `prometheus`), JSON napló, kérés-azonosító |
| Tesztek | JUnit 5, Mockito, AssertJ; integráció: Testcontainers (PostgreSQL 16), MockMvc |
| Minőség | Checkstyle, JaCoCo (küszöb: 70%) |

## Parancsok

```bash
./mvnw verify                                            # fordítás, unit + integrációs tesztek, lefedettség
./mvnw test                                              # csak unit tesztek
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev    # futtatás (adatbázis: lásd lent)
```

Windowson `mvnw.cmd`. Az integrációs tesztekhez Docker kell (Testcontainers); ha már fut egy
PostgreSQL, a `TEST_DB_URL`, `TEST_DB_USER`, `TEST_DB_PASSWORD` változókkal arra is ráállíthatók.

Fejlesztői adatbázis a repó gyökeréből: `docker compose -f ParcelAPI/compose.yaml --env-file .env up -d`
(a `.env` a gyökérben, mintája a `.env.example`).

## Profilok

| Profil | Mire | Demó adatok | Napló |
|---|---|---|---|
| (nincs) / `prod` | éles | nincs; az első admin a `APP_BOOTSTRAP_ADMIN_*` változókból | JSON |
| `demo` | bemutató, a gyökér `compose.yaml` alapértéke | igen | a `LOG_FORMAT` szerint |
| `dev` | helyi fejlesztés; a gyökér `.env`-jét maga olvassa | igen | olvasható szöveg, DEBUG |
| `test` | integrációs tesztek | igen | – |

## Mappaszerkezet

```
src/main/java/org/example/
  controller/    REST végpontok (/api/v1)
  service/       üzleti szabályok (állapotgép, kapacitás, átvételi kód, lejárat)
  models/        entitások, DTO-k, enumok, repository-k
  mapper/        entitás ↔ DTO (MapStruct)
  security/      JWT, felhasználó betöltése, bejelentkezési korlát
  config/        biztonsági, Jackson-, ütemezési beállítások
  exception/     saját kivételek, egységes hibaválasz
  web/           kérés-azonosító szűrő, kliens IP
src/main/resources/
  db/migration/  Flyway séma (V1)
  db/seed/       demó adatok (V1000)
src/test/java/org/example/
  …              unit tesztek csomagonként
  it/            integrációs és szerződéstesztek (Testcontainers)
```
