# C4: Component – a ParcelAPI backend

![C4 Component](diagrams/c4_component.svg)

| Komponens (csomag) | Felelősség | Kulcsosztályok |
|---|---|---|
| `web` | kérés-azonosító (MDC, válaszfejléc), egységes hibaválasz-gyártó, kliens IP | `RequestIdFilter`, `ErrorResponses`, `ClientIpResolver` |
| `security` | JWT kiadása/ellenőrzése, felhasználó betöltése tokenből, JSON 401/403, bejelentkezési korlát | `JwtService`, `JwtAuthenticationFilter`, `AppUserDetailsService`, `LoginRateLimiter`, `RestAuthenticationEntryPoint`, `RestAccessDeniedHandler` |
| `config` | biztonsági lánc és szerepkörszabályok, óra (UTC), JPA auditing, típusos beállítások, OpenAPI, első admin létrehozása | `SecurityConfig`, `ClockConfig`, `JpaAuditingConfig`, `*Properties`, `BootstrapAdminRunner` |
| `controller` | REST végpontok (`/api/v1`), DTO-validáció, OpenAPI annotációk; üzleti logikát nem tartalmaz | `ParcelController`, `ClientController`, `ApmController`, `UserController`, `AuthController`, … |
| `service` | üzleti szabályok és tranzakciók: állapotgép, kapacitás, átvételi kód, lejárat, értesítés, audit, adatszűkítés | `ParcelService`, `ParcelExpiryService`, `ParcelExpiryJob`, `AuthService`, `UserService`, `ClientService`, `ApmService`, `DashboardService` |
| `models` | entitások (`@Version`), DTO-k, enumok (`ParcelStatusEnum` állapotgép), repository-k | `entity/*`, `dto/*`, `enums/*`, `repository/*` |
| `mapper` | entitás ↔ DTO leképezés (MapStruct, fordítási időben generált) | `ParcelMapper`, `ClientMapper`, `TrackingMapper` |
| `exception` | üzleti kivételek és a globális hibakezelő | `GlobalExceptionHandler`, `NotFoundException`, `BadRequestException`, `ConflictException`, … |
| `db/migration`, `db/seed` | séma (Flyway V1) és demó adatok (V1000, csak `demo`/`dev`/`test` profilban) | `V1__initial_schema.sql`, `V1000__demo_data.sql` |

## Rétegszabályok

- A controller csak a service-t hívja; a service nem ismeri a HTTP-t (kivéve a jogosultsághoz kapott
  `AppUserPrincipal`-t).
- Minden módosító művelet egy tranzakcióban rögzíti az állapotváltást, a nyomkövetést, az értesítést
  és az auditot – vagy mindet, vagy egyiket sem.
- Kivétel: a lejárt átvételi kísérletnél a lejárat **külön tranzakcióban** (`REQUIRES_NEW`) mentődik,
  hogy a 400-as válasz miatti visszagörgetés ne vesse el ([ADR-0008](adr/0008-parcel-state-machine-and-expiry.md)).
- Az idő mindenhol az injektált `Clock`-ból jön (UTC), így a lejárat és a tokenek tesztelhetők.

## A gateway komponensei

| Komponens | Felelősség |
|---|---|
| `controller.GatewayController` | egyetlen végpont: `/gateway-api/v1/**` (GET, POST, PUT, PATCH, DELETE) |
| `service.DataService` | útvonal-ellenőrzés, engedélyezett fejlécek továbbítása, méretkorlát, a válasz változatlan visszaadása |
| `config.ParcelAPIConfig` | JDK HttpClient (HTTP/1.1, időkorlátok, átirányítás tiltva) |
| `exception.GatewayExceptionHandler` | 502/504/413/404 a backenddel azonos hibaszerkezetben |
| `health.BackendHealthIndicator` | readiness: a backend readiness-e |
| `web.RequestIdFilter` | kérés-azonosító + hozzáférési napló |
