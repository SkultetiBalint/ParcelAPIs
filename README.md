# ParcelAPI — Csomagautomata-kezelő rendszer

Webes alkalmazás csomagautomaták (APM — Automated Parcel Machine) és az automatákon átfutó csomagok teljes életciklusának nyomon követésére. Három mikroszolgáltatás (backend API, gateway, frontend) együtt alkotja a rendszert.

## Architektúra

```
┌─────────────────────┐        ┌──────────────────────┐        ┌──────────────────────┐
│   ParcelFrontend    │ HTTP   │   ParcelAPIGateway   │ Feign  │      ParcelAPI       │
│   Angular 19        │ ─────► │   Spring Boot 3      │ ─────► │   Spring Boot 3      │
│   :4200             │        │   :8082              │        │   :8081              │
└─────────────────────┘        └──────────────────────┘        └──────────┬───────────┘
                                                                          │ JPA
                                                                          ▼
                                                                ┌──────────────────────┐
                                                                │     PostgreSQL       │
                                                                │   :5432 / parcelapi  │
                                                                └──────────────────────┘
```

A frontend kizárólag a gateway-jel kommunikál, a gateway pedig a JWT tokent továbbítja a belső ParcelAPI-nak. Ez egyetlen belépési pontot ad a kliensnek és tisztán szétválasztja a publikus szerződést a belső modelltől.

## Modulok

### `ParcelAPI/` — fő üzleti backend
- Spring Boot 3.0.5, Java 17, Spring Data JPA, Spring Security
- PostgreSQL adatbázis, Hibernate, MapStruct, JJWT, Bean Validation, springdoc-openapi
- 8 REST controller, 7 service, 7 repository, 7 JPA entity

### `ParcelAPIGateway/` — gateway / egyetlen belépési pont
- Spring Boot, Spring Cloud OpenFeign, JWT továbbítás
- Egységes `/gateway-api/**` névteret biztosít a kliensnek

### `ParcelFrontend/` — Angular UI
- Angular 19 standalone komponensekkel
- Tailwind CSS, Lucide ikonok, custom designrendszer
- Magyar nyelvű felület, role-alapú menü (ADMIN / OPERATOR / CLIENT)

## Domain modell

| Entitás | Leírás |
|---|---|
| **Client** | Ügyfél (feladó / címzett / belső felhasználó). Szerepkörök: `ADMIN`, `OPERATOR`, `CLIENT`. |
| **Apm** | Automatizált csomagautomata: kód, kapacitás, aktuális kihasználtság. |
| **Parcel** | Csomag teljes életciklusa: feladó, címzett, célautomata, súly, méret, státusz. |
| **Tracking** | Csomag események időrendben (létrehozás, kiszállítás, átvétel). |
| **Notification** | Klienseknek küldött rendszeres értesítések. |
| **AuditLog** | Minden fontos műveletet rögzítő audit napló. |

### Csomag státusz életciklus

```
REGISTERED → IN_TRANSIT → AT_DEPOT → DELIVERED_TO_APM → READY_FOR_PICKUP → PICKED_UP
                                                              │
                                                              └─► EXPIRED (3 napos határidő után)
```

## Kulcs üzleti szabályok

- A pickup kód 8 karakteres random hex (UUID alapján).
- A csomagnak 3 napos pickup határideje van; lejárat után automatikusan `EXPIRED`-re vált a következő pickup kísérletkor.
- Az APM csak akkor fogad új csomagot, ha `currentLoad < capacity`.
- A feladó és címzett nem lehet ugyanaz az e-mail.
- Csak `ACTIVE` státuszú ügyfél küldhet/fogadhat csomagot.
- Sikeres pickup csökkenti az APM `currentLoad`-ját, sikeres kiszállítás növeli.
- Minden státuszváltáshoz tracking esemény + értesítés + audit napló keletkezik.

## Indítás lokálisan

### Előfeltételek
- Java 17+
- Maven 3.9+
- Node.js 20+ és npm
- PostgreSQL 14+ (vagy `compose.yaml` futtatása)

### 1. Adatbázis indítása

```bash
docker compose up -d
```

vagy kézzel:
```bash
createdb parcelapi
createuser parcel_user --password   # parcel_password
psql -d parcelapi -f ParcelAPI/src/main/resources/db/schema.sql
```

### 2. ParcelAPI (8081)

```bash
cd ParcelAPI
mvn spring-boot:run
```

Környezeti változókkal felülírható (`SPRING_DATASOURCE_URL`, `SECURITY_JWT_SECRET`, `APP_AUTH_ADMIN_USERNAME` stb.).

### 3. Gateway (8082)

```bash
cd ParcelAPIGateway
mvn spring-boot:run
```

### 4. Frontend (4200)

```bash
cd ParcelFrontend
npm install
npm start
```

Megnyitva: <http://localhost:4200>

### Demo felhasználók

| Role | Felhasználónév | Jelszó |
|---|---|---|
| ADMIN | `admin` | `adminpass` |
| OPERATOR | `apiuser` | `apipass` |
| CLIENT | `clientuser` | `clientpass` |

## API dokumentáció

OpenAPI / Swagger UI: <http://localhost:8081/swagger-ui.html>

Kulcsfontosságú endpointok:

| Metódus | Útvonal | Leírás | Szerep |
|---|---|---|---|
| POST | `/auth/login` | Bejelentkezés, JWT token | Public |
| GET  | `/api/dashboard/summary` | Aggregált dashboard adatok | Hitelesített |
| GET  | `/api/parcels/all` | Csomagok listája | Hitelesített |
| POST | `/api/parcels` | Új csomag létrehozása | OPERATOR/ADMIN |
| PATCH| `/api/parcels/{id}/deliver-to-apm` | Csomag kiszállítása APM-be | OPERATOR/ADMIN |
| PATCH| `/api/parcels/{id}/pickup` | Csomag átvétele pickup kóddal | CLIENT/OPERATOR |
| GET  | `/api/apms/all` | Automaták listája | Hitelesített |
| POST | `/api/apms` | Új automata létrehozása | ADMIN |

A gateway oldalán minden végpont a `/gateway-api` prefixet kapja.

### Hibakezelés

Minden hiba egységes JSON-ban érkezik:

```json
{
  "httpStatusCode": 400,
  "ownStatusCode": 2001,
  "message": "Érvénytelen mezők: 3",
  "timestamp": "2026-04-27T10:15:30",
  "path": "/api/parcels",
  "fieldErrors": [
    { "field": "weight", "rejectedValue": null, "message": "A súly megadása kötelező" },
    { "field": "senderEmail", "rejectedValue": "abc", "message": "Érvénytelen feladó e-mail cím" }
  ]
}
```

`ownStatusCode` mezők (kivonat):
- `1001`–`1006`: NotFound jellegű hibák (CLIENT_NOT_FOUND, PARCEL_NOT_FOUND, …)
- `2000`: BAD_REQUEST
- `2001`: VALIDATION_ERROR
- `2002`: INVALID_STATUS_TRANSITION
- `2003`: APM_CAPACITY_FULL
- `2004`: INVALID_PICKUP_CODE
- `9999`: INTERNAL_ERROR

## Tesztelés

```bash
cd ParcelAPI
mvn test
```

A teszt-suite az alábbiakat fedi:

- `ParcelServiceTest` — fő üzleti logika (létrehozás, kiszállítás APM-be, átvétel pickup kóddal, soft-delete)
- `ApmServiceTest` — APM létrehozás, duplikált kód
- `DashboardServiceTest` — összefoglaló aggregálás
- `GlobalExceptionHandlerTest` — hibaválasz formátum, mezőszintű validáció
- `ParcelControllerTest`, `ClientControllerTest`, `EventControllerTest`, `TrackingControllerTest` — MockMvc kontroller tesztek

## Frontend funkciók

- **Login** — JWT token beszerzés, demo felhasználók
- **Dashboard** — élő statisztikák, 14 napos trend, top kihasználtságú APM-ek, legutóbbi csomagok
- **Csomagok** — listázás, részletek, létrehozás, kiszállítás, átvétel, tracking timeline, audit log
- **Automaták** — kihasználtság vizualizáció, új automata létrehozás (ADMIN)
- **Értesítések** — olvasott / olvasatlan szűrés, megjelölés olvasottnak

## Mappastruktúra

```
ParcelAPI/
├── ParcelAPI/              # fő backend
│   ├── src/main/java/org/example/
│   │   ├── controller/     # REST endpointok
│   │   ├── service/        # üzleti logika
│   │   ├── models/
│   │   │   ├── entity/     # JPA entitások
│   │   │   ├── dto/        # request/response DTO-k
│   │   │   ├── enums/      # státusz enumok
│   │   │   └── repository/ # Spring Data repository-k
│   │   ├── mapper/         # MapStruct mapperek
│   │   ├── security/       # JWT filter, util, entry point
│   │   ├── config/         # Spring Security, OpenAPI
│   │   └── exception/      # GlobalExceptionHandler + saját kivételek
│   └── src/test/           # JUnit 5 + Mockito tesztek
├── ParcelAPIGateway/       # gateway, csak proxy
└── ParcelFrontend/         # Angular 19 + Tailwind
```

## Technológiai választások indoklása

- **Spring Boot + Spring Data JPA**: kiforrott, sok bevált pattern (transactional service, @Validated, audit listener), kevés boilerplate.
- **MapStruct**: compile-time DTO mapping, nincs runtime reflection.
- **Lombok**: `@Data`, `@Builder` — boilerplate eltávolítása.
- **JWT**: stateless auth, mikro­szol­gál­ta­tá­sok közt egyszerűen továbbítható.
- **Angular 19 standalone**: NgModule-ok elhagyva, gyorsabb HMR, modern API.
- **Tailwind CSS**: gyors prototipizálás, konzisztens design tokenek nélkül CSS-bloat.
- **Feign**: deklaratív HTTP kliens a gateway → backend hívásokhoz.

## Licenc

Ez egy szakdolgozati projekt. Anthropic / harmadik fél kódot nem tartalmaz az MIT-kompatibilis függőségeken kívül.
