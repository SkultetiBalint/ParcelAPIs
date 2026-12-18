# ParcelAPI Gateway

A rendszer egyetlen kívülről elérhető API-belépési pontja. Minden `/gateway-api/v1/**`
kérést változtatás nélkül továbbít a ParcelAPI `/api/v1/**` végpontjaira. Üzleti
logikát és adatbázist nem tartalmaz; a hitelesítést és a jogosultság-ellenőrzést a
ParcelAPI végzi a továbbított `Authorization` fejléc alapján.

A teljes rendszer leírása és indítása: a repó gyökerében lévő `README.md`.

## Feladatai

| Feladat | Megvalósítás |
|---|---|
| Útvonal-továbbítás | `/gateway-api/v1/<útvonal>?<query>` → `<backend>/api/v1/<útvonal>?<query>` (GET, POST, PUT, PATCH, DELETE) |
| Fejlécek | továbbmegy: `Authorization`, `Content-Type`, `Accept`, `Accept-Language`, `X-Request-Id`, `X-Forwarded-For/Proto`; minden más (pl. `Cookie`) nem |
| Válasz | a backend státusza és törzse változatlanul; fejlécek közül csak `Content-Type`, `Retry-After`, `Location`, `Cache-Control`, `Content-Disposition` |
| Kérés-azonosító | `X-Request-Id` átvétele vagy generálása, továbbítása, visszaadása, naplózása |
| Hibák | backend nem elérhető: **502** (9001), időtúllépés: **504** (9002), túl nagy kérés: **413** (2010), ismeretlen útvonal: **404** – a ParcelAPI-val azonos hibaszerkezetben |
| Biztonság | CORS (konfigurálható originek), biztonsági fejlécek (CSP, X-Frame-Options, nosniff), gyanús útvonalak elutasítása |
| Üzemeltetés | `/actuator/health/liveness`, `/actuator/health/readiness` (a backendet is ellenőrzi), `/actuator/info`, `/actuator/prometheus` |

## Beállítások (környezeti változók)

| Változó | Alapérték | Jelentés |
|---|---|---|
| `SERVER_PORT` | `8082` | a gateway portja |
| `GATEWAY_BACKEND_URL` | `http://localhost:8081` | a ParcelAPI címe (compose-ban `http://parcel-api:8081`) |
| `GATEWAY_CONNECT_TIMEOUT` | `PT2S` | kapcsolódási időkorlát |
| `GATEWAY_READ_TIMEOUT` | `PT15S` | válasz-időkorlát (túllépésnél 504) |
| `GATEWAY_MAX_BODY_SIZE` | `1MB` | legnagyobb kéréstörzs |
| `GATEWAY_ALLOWED_ORIGINS` | `http://localhost:4200` | CORS originek vesszővel elválasztva; a `compose.yaml` a felület címét (`http://localhost:8080`), a `compose.prod.yaml` a `https://${DOMAIN_NAME}` címet adja meg |

## Fejlesztés

```bash
./mvnw verify            # checkstyle + tesztek + lefedettség (JaCoCo, küszöb 80%)
./mvnw spring-boot:run   # a ParcelAPI-nak a GATEWAY_BACKEND_URL címen futnia kell
```

A tesztek valódi HTTP kapcsolaton, egy tesztben indított álbackenddel ellenőrzik a
továbbítást, a fejléceket, a státuszokat, az időtúllépést, a méretkorlátot és a CORS-t.

## Docker

```bash
docker build -t parcel-gateway .
docker run -p 8082:8082 -e GATEWAY_BACKEND_URL=http://host.docker.internal:8081 parcel-gateway
```
