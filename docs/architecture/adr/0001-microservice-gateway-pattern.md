# ADR-0001 — Microservice Gateway pattern alkalmazása

| Mező | Érték |
|---|---|
| Státusz | Elfogadva |
| Dátum | 2026-03-12 |
| Döntéshozó | Skulteti Bálint |
| Kontextus | Szakdolgozati projekt — ParcelAPI |

## Kontextus

A ParcelAPI projekt egy csomagautomata-kezelő rendszer, amelyet több kliens fog hívni: webes
frontend (Angular), és potenciálisan külső integrációk is (pl. partner SaaS-ok). A backendnek
hozzáférést kell biztosítania az adatokhoz, miközben:

- A publikus API stabil szerződéssel rendelkezik (verziókezelés, breaking change kontroll).
- A belső modell szabadon refaktorálható.
- A hitelesítés (JWT) egységes belépési ponton történik.
- A frontend egyetlen URL-t ismer, nem kell a belső szolgáltatás-topológiát ismernie.

Két fő alternatíva merült fel:

1. **Monolit** — egyetlen Spring Boot alkalmazás, amely a frontendet közvetlenül szolgálja ki.
2. **Gateway pattern** — két (vagy több) Spring Boot service, ahol a gateway egy vékony proxy
   réteg a frontend és a belső API között.

## Döntés

**A gateway pattern-t választjuk** két különálló Spring Boot modullal:

- `ParcelAPI` — a tényleges üzleti logika, JPA entitások, üzleti szabályok.
- `ParcelAPIGateway` — vékony proxy réteg (Spring Cloud OpenFeign + OkHttp), amely fogadja a
  publikus kéréseket és továbbítja a `ParcelAPI`-nak.

```
Frontend (Angular, :4200)
        │
        ▼
ParcelAPIGateway (:8082)   ← publikus belépési pont
        │ Feign + OkHttp
        ▼
ParcelAPI (:8081)          ← belső API + DB
        │
        ▼
PostgreSQL (:5432)
```

## Indoklás

### Előnyök

- **Egyszerű publikus szerződés**: a frontend és a partnerek csak a `gateway-api/**` URL-eket
  ismerik. A belső controller-eket szabadon átalakíthatjuk.
- **Egységes hitelesítés**: a gateway átveheti a JWT validációt, mielőtt a kérést továbbküldené.
  (Most a backend csinálja, de a pattern lehetővé teszi a központosítást.)
- **Egységes hibakezelés**: a `GatewayExceptionHandler` átlátszóan továbbítja a backend
  válaszait, miközben kezelheti a hálózati hibákat (timeout, kapcsolódási hiba).
- **Skálázhatóság**: a backend és a gateway külön deployolható és skálázható — pl. több
  gateway instance-ot is futtathatunk a load mögött.
- **Independent deploy**: a backend leállítás nélkül updateelhető, ha a gateway buffer-eli a
  kéréseket vagy 503-mal dob.
- **CORS központosítás**: a CORS a gateway-en kezelt, a belső API-n nem kell vele foglalkozni.

### Hátrányok

- **Két folyamat futtatása fejlesztés közben** — operatívan bonyolultabb mint egy monolit.
  Mitigáció: `docker compose` egyetlen paranccsal indítja.
- **Hálózati overhead** — minden kérés egy plus hop-on megy keresztül. Mitigáció: a két
  service ugyanazon a host-on fut, így localhost loopback (~milliszekundum overhead).
- **Code duplikáció a DTO-knál** — a Feign client interfész és a DTO-k másolása szükséges.
  Mitigáció: tudatosan vállalt, a függetlenség értékesebb mint a kód-újrahasznosítás.

## Alternatívák

### Monolit (egyetlen Spring Boot app)

**Előnyei**: egyszerűbb deploy, kevesebb boilerplate, gyorsabb fejlesztés egy indulásnál.
**Hátrányai**: a frontend a belső modellt látja, refaktorálás nehéz; a security és a hibakezelés
keveredik a business logikával; a partnerek nehezen integrálhatnak vele.

**Miért nem ezt választottuk**: a szakdolgozat egyik tanulási célja a microservice
architektúra megismerése volt. Plusz a piaci visszajelzések alapján (Gábor IT vezető
interjúja, INT-003) az on-prem deployment és a vendor-lock elkerülése követelmény —
ehhez a moduláris felépítés értékesebb.

### API Gateway termékek (Spring Cloud Gateway, Kong, Traefik)

**Előnyei**: kész, harcolt kódbázis, sok funkció (rate limiting, circuit breaker).
**Hátrányai**: extra futtatási környezet (Java, Docker), tanulási idő, túlméretezett
egy szakdolgozati projektre.

**Miért nem ezt választottuk**: a Spring Cloud Gateway reactive Webflux-on alapszik, ami
extra komplexitás. A Kong/Traefik telepítés és konfig egy Docker compose-szal is járna.
A `Spring Cloud OpenFeign` egy egyszerű, deklaratív HTTP kliens — pont ennyi kell.

## Következmények

- A `ParcelAPI`-ban minden controller `/api/**` prefix alatt él.
- A `ParcelAPIGateway`-ben minden végpont `/gateway-api/**` prefix alatt él.
- A frontend csak a gateway-en keresztül kommunikál (`http://localhost:8082/gateway-api`).
- Új végpont esetén a Feign client interfészt és a gateway controller-t is bővíteni kell.
- A `GatewayExceptionHandler` minden Feign hibát átlátszóan továbbít — nincs státuszkód-elveszés.

## Tanulságok a sprint során

- **A default Java HttpURLConnection nem támogatja a PATCH-et**: csak akkor derült ki, amikor
  a notification olvasott-jelölést és a pickup műveletet implementáltam. Megoldás:
  `feign-okhttp` dependency + `spring.cloud.openfeign.okhttp.enabled=true`.
- **Gateway-szintű exception handler kötelező**: enélkül a Feign 4xx/5xx válaszok
  automatikusan 500-zá konvertálódnak a klienseknek, ami félrevezető hibaüzeneteket okoz.

## Referenciák

- [Spring Cloud OpenFeign documentation](https://cloud.spring.io/spring-cloud-openfeign/)
- [API Gateway pattern (microservices.io)](https://microservices.io/patterns/apigateway.html)
- INT-003 (Gábor, IT vezető) — on-prem és microservice igények
- INT-005 (Tamás, üzemeltető) — egyszerű, áttekinthető rendszerigény
