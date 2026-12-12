# API – ParcelAPI REST v1

- **Böngészőből (gatewayen át):** `{origin}/gateway-api/v1/...` – helyben `http://localhost:8080/gateway-api/v1`
- **Belső (backend):** `http://parcel-api:8081/api/v1/...` – kívülről nem érhető el
- **OpenAPI:** a backend generálja: `/v3/api-docs`, Swagger UI: `/swagger-ui.html` (fejlesztéskor:
  `cd ParcelAPI && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`, majd `http://localhost:8081/swagger-ui.html`)
- **Formátum:** JSON, UTF-8; időpontok ISO-8601 UTC (`2026-03-02T10:15:30.000Z`); súly kg-ban, 2 tizedes
- **Verziózás:** az útvonalban (`/v1`); nem visszafelé kompatibilis változás új verziót kap ([ADR-0007](../02_architecture/adr/0007-rest-api-versioning-and-error-model.md))

A dokumentált végpontok és az OpenAPI egyezését a `ContractIT` teszt ellenőrzi.

## Hitelesítés

1. `POST /auth/login` → `token` (JWT, HS256, alapértelmezés 1 óra), `expiresAt`, `role`, `clientId`.
2. Minden további kérés: `Authorization: Bearer <token>`.
3. A szerver minden kérésnél az adatbázisból tölti a felhasználót: letiltott fiók → 401; a
   jogosultság az aktuális szerepkör szerint dől el.
4. Bejelentkezési korlát: IP-címenként `LOGIN_RATE_LIMIT_MAX_ATTEMPTS` (10) kísérlet / `LOGIN_RATE_LIMIT_WINDOW` (1 perc); túllépéskor 429 + `Retry-After` (mp).

```http
POST /gateway-api/v1/auth/login
Content-Type: application/json

{"username": "operator", "password": "Operator123!"}
```
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresAt": "2026-03-02T11:15:30Z",
  "username": "operator",
  "role": "OPERATOR",
  "clientId": null
}
```

## Jogosultsági mátrix

✓ = engedélyezett, – = 403, **saját** = csak a saját adat, idegenre 404.

| Végpont | ADMIN | OPERATOR | CLIENT | Token nélkül |
|---|:-:|:-:|:-:|:-:|
| `POST /auth/login`, `GET /public/stats/active-apm-count` | ✓ | ✓ | ✓ | ✓ |
| `GET /auth/me` | ✓ | ✓ | ✓ | 401 |
| `GET /users`, `POST /users`, `PATCH /users/{id}/enabled` | ✓ | – | – | 401 |
| `GET/POST/PUT /clients…`, `GET /clients/stats/…` | ✓ | ✓ | – | 401 |
| `DELETE /clients/{id}` | ✓ | – | – | 401 |
| `GET /apms` | ✓ | ✓ | ✓ | 401 |
| `POST /apms`, `PATCH /apms/{id}/active` | ✓ | – | – | 401 |
| `GET /parcels`, `GET /parcels/{id}`, `GET /parcels/{id}/trackings` | ✓ | ✓ | saját | 401 |
| `POST /parcels`, `PUT /parcels/{id}`, `PATCH …/status`, `…/deliver-to-apm`, `…/return` | ✓ | ✓ | – | 401 |
| `PATCH /parcels/{id}/pickup` | ✓ | ✓ | saját (címzett) | 401 |
| `GET /parcels/{id}/pickup-code` | – | – | saját (címzett) | 401 |
| `GET /parcels/{id}/audit`, `GET /audit` | ✓ | ✓ | – | 401 |
| `DELETE /parcels/{id}` | ✓ | – | – | 401 |
| `GET /notifications/me` | ✓ (üres) | ✓ (üres) | saját | 401 |
| `GET /notifications?clientId=` | ✓ | ✓ | – | 401 |
| `PATCH /notifications/{id}/read` | ✓ | ✓ | saját | 401 |
| `GET /dashboard/summary` | ✓ | ✓ | – | 401 |

Ellenőrzés: `SecurityIT` (27 szerepkör–végpont pár), `ParcelScopingIT`.

## Végpontok

### Hitelesítés

| Metódus, útvonal | Kérés | Válasz |
|---|---|---|
| `POST /auth/login` | `{username (1–64), password (1–128)}` | 200 `LoginResponse`; 400, 401 (3003), 429 (3004) |
| `GET /auth/me` | – | 200 `{username, role, clientId, clientName}` |

### Felhasználói fiókok (ADMIN)

| Metódus, útvonal | Kérés | Válasz |
|---|---|---|
| `GET /users` | – | 200 `[{id, username, role, clientId, clientName, enabled, createdAt}]` |
| `POST /users` | `{username: ^[a-z0-9._-]{3,64}$, password: 8–128, betű és szám, role, clientId}` – CLIENT-nél `clientId` kötelező, máskor tilos | 201; 400; 409 (foglalt név vagy az ügyfélnek már van fiókja) |
| `PATCH /users/{id}/enabled?value=true|false` | – | 200; 400 (saját fiók letiltása); 404 (1007) |

### Ügyfelek (ADMIN, OPERATOR; törlés: ADMIN)

| Metódus, útvonal | Kérés | Válasz |
|---|---|---|
| `GET /clients` | – | 200 aktív ügyfelek név szerint |
| `GET /clients/page?page=0&size=20&sort=clientName` | – | 200 Spring `Page` |
| `GET /clients/{id}` | – | 200; 404 (1001) |
| `POST /clients` | `{clientName 2–200, address 4–255, zipcode ^[0-9]{4,10}$, city 2–120, phone ^\+?[0-9]{9,15}$, email ≤255}` | 201; 400; 409 (foglalt e-mail) |
| `PUT /clients/{id}` | mint fent, `email` nélkül (nem módosítható); csak a megadott mezők változnak | 200; 400; 404 |
| `DELETE /clients/{id}` | – (logikai törlés: INACTIVE, a fiókja letiltva) | 204; 404 |
| `GET /clients/stats/top-senders` | – | 200 `[{clientName, parcelCount}]` (3 legtöbbet feladó) |
| `GET /clients/stats/inactive-last-month` | – | 200 `["e-mail", …]` (az elmúlt egy hónapban nem adtak fel csomagot) |

### Automaták

| Metódus, útvonal | Kérés | Válasz |
|---|---|---|
| `GET /apms` | – | 200 `[{id, apmCode, name, address, zipcode, city, capacity, currentLoad, active}]` |
| `POST /apms` (ADMIN) | `{apmCode ^APM-[A-Z0-9-]{2,20}$, name, address, zipcode, city, capacity 1–1000}` | 201 (üres, aktív); 409 (foglalt kód) |
| `PATCH /apms/{id}/active?value=` (ADMIN) | – | 200; 400 (csomagot tartalmazó automata nem inaktiválható); 404 (1005) |

### Csomagok

| Metódus, útvonal | Kérés | Válasz / szabály |
|---|---|---|
| `GET /parcels` | – | 200; munkatársnak minden, ügyfélnek a sajátjai (feladó vagy címzett), legújabb elöl |
| `GET /parcels/{id}` | – | 200; 404 (1003) ha nincs vagy nem a sajátja |
| `POST /parcels` | `{parcelNumber ^PCL-[A-Z0-9-]{3,30}$, senderEmail, receiverEmail, targetApmId, weight 0.01–50.00, sizeCategory SMALL/MEDIUM/LARGE}` | 201 `REGISTERED`; 400 (feladó = címzett, mezőhiba); 404 (inaktív/ismeretlen ügyfél vagy automata); 409 (foglalt szám) |
| `PUT /parcels/{id}` | `{targetApmId?, weight?, sizeCategory?}` | 200; 400 (2002) ha már automatában van vagy lezárult |
| `PATCH /parcels/{id}/status` | `{status: IN_TRANSIT | AT_DEPOT}` | 200; 400 (2002) más állapot vagy szabálytalan átmenet |
| `PATCH /parcels/{id}/deliver-to-apm` | `{apmId}` | 200 `READY_FOR_PICKUP`, foglaltság +1, átvételi kód és határidő; 400 (2002, 2003); 404 (1005) |
| `PATCH /parcels/{id}/pickup` | `{pickupCode ^[A-Za-z0-9]{4,16}$}` (kis-/nagybetű mindegy) | 200 `PICKED_UP`, foglaltság −1; 400 (2002, 2004, 2007) |
| `PATCH /parcels/{id}/return` | – | 200 `RETURNED`; 400 (2002) ha nem `EXPIRED` |
| `DELETE /parcels/{id}` (ADMIN) | – | 204 (logikai törlés); 400 ha nem `REGISTERED` |
| `GET /parcels/{id}/pickup-code` (CLIENT, címzett) | – | 200 `{parcelId, parcelNumber, pickupCode, pickupDeadline, apmCode, apmName, apmAddress}`; 400 ha nem átvehető; 404 ha nem ő a címzett |
| `GET /parcels/{id}/trackings?sort=asc|desc` | – | 200 `[{id, parcelId, apmId, apmCode, eventType, eventDescription, createdBy, eventDate}]` |
| `GET /parcels/{id}/audit` | – | 200 `[{id, entityType, entityId, action, performedBy, details, createdAt}]` |

A csomag válaszobjektuma (`ParcelResponse`) **soha nem tartalmazza az átvételi kódot**:

```json
{
  "id": 42, "parcelNumber": "PCL-ABC123",
  "senderId": 2, "senderEmail": "bela.kovacs@example.hu", "senderName": "Kovács Béla",
  "receiverId": 1, "receiverEmail": "anna.nagy@example.hu", "receiverName": "Nagy Anna",
  "targetApmId": 1, "targetApmCode": "APM-BP01", "targetApmName": "Budapest Astoria",
  "currentStatus": "READY_FOR_PICKUP", "weight": 1.25, "sizeCategory": "SMALL",
  "pickupDeadline": "2026-03-05T10:15:30.000Z", "deliveredToApmAt": "2026-03-02T10:15:30.000Z",
  "pickedUpAt": null, "createdAt": "2026-03-01T08:00:00.000Z", "updatedAt": "2026-03-02T10:15:30.000Z"
}
```

Példa – kiszállítás megtelt automatába:

```http
PATCH /gateway-api/v1/parcels/42/deliver-to-apm
Authorization: Bearer eyJ...
Content-Type: application/json

{"apmId": 2}
```
```json
{
  "httpStatusCode": 400, "ownStatusCode": 2003,
  "message": "Az automata megtelt: APM-BP02. Válassz másik automatát.",
  "timestamp": "2026-03-02T10:16:02.114Z",
  "path": "/api/v1/parcels/42/deliver-to-apm",
  "requestId": "7c1f0b7e-4f0a-4c51-9f0e-3b1c2d0e9a11"
}
```

### Értesítések

| Metódus, útvonal | Válasz |
|---|---|
| `GET /notifications/me` | 200 a bejelentkezett ügyfél értesítései (munkatársnak üres lista) |
| `GET /notifications?clientId=` | 200 egy ügyfél értesítései (munkatárs) |
| `PATCH /notifications/{id}/read` | 200; 404 (1006) ha nincs vagy nem a sajátja |

Típusok: `PARCEL_CREATED`, `STATUS_CHANGED`, `PARCEL_READY_FOR_PICKUP` (tartalmazza a kódot és a
határidőt), `PICKUP_CONFIRMED`, `PICKUP_EXPIRED`, `PARCEL_RETURNED`.

### Áttekintés, audit, publikus

| Metódus, útvonal | Válasz |
|---|---|
| `GET /dashboard/summary` | számlálók, `parcelsByStatus`, `parcelsBySize`, `parcelsLast14Days`, `topApmsByUtilization` (5), `recentParcels` (10) |
| `GET /audit?entityType=PARCEL|APM|CLIENT|USER&entityId=` | auditbejegyzések, legújabb elöl |
| `GET /public/stats/active-apm-count` | `{"count": 7}` (bejelentkezés nélkül) |

## Hibamodell

Lásd [error_handling.md](error_handling.md): minden hiba ugyanazt az objektumot adja (`httpStatusCode`,
`ownStatusCode`, `message`, `timestamp`, `path`, `requestId`, opcionálisan `fieldErrors`).

## Idempotencia, újrapróbálás, párhuzamosság

- A `GET` kérések biztonságosan ismételhetők.
- `POST /parcels`: a csomagszám egyedi kulcs, így az ismételt beküldés nem hoz létre duplikátumot (409).
- Az állapotváltások állapotfüggők: egy már végrehajtott átmenet ismétlése 400-at (2002) ad, nem hajtódik végre kétszer.
- Párhuzamos módosításnál (ugyanaz a csomag vagy automata) a második kérés 409-et (2006) kap; a kliens
  frissítse az adatot és próbálja újra. Újrapróbálási irányelvek: [error_handling.md](error_handling.md#újrapróbálás).

## Visszaélés elleni védelem

Bejelentkezési korlát (429), kéréstörzs legfeljebb 1 MB (413, gateway és Caddy), átvételi kód csak a
címzettnek, idegen rekord 404 (a létezés sem derül ki), szigorú bemenet-validáció minden végponton.
