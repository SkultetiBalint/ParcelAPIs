# Megfigyelhetőség

## Naplózás

| Szempont | Megoldás |
|---|---|
| Formátum | konténerben JSON (Spring Boot `logstash` formátum, `LOG_FORMAT=logstash`); fejlesztéskor olvasható szöveg |
| Kérés-azonosító | `X-Request-Id`: a gateway generálja vagy átveszi (biztonságos formátum esetén), továbbadja; mindkét szolgáltatás minden sorában `requestId` mező; a válaszfejlécben és minden hibaválaszban is |
| Szintek | `INFO`: hozzáférési napló (gateway), üzleti események (csomag lejárt, sikeres/sikertelen bejelentkezés), 4xx hibák kóddal; `WARN`: adatintegritási hiba, backend időtúllépés; `ERROR`: váratlan kivétel teljes stack trace-szel, backend nem elérhető |
| Mit NEM naplóz a rendszer | jelszó, token, átvételi kód, név, e-mail, telefonszám, cím, kéréstörzs, lekérdezési paraméterek, IP-cím |
| Hol | `docker compose logs <szolgáltatás>`; Docker naplóforgatás 10 MB × 3 / konténer |

Naplóminta (a mezőnevek a Spring Boot logstash formátumát követik; a sorok a kódban lévő üzenetekből
származnak – valós futásból vett mintát ide kell másolni: [IDE KELL ADAT]):

```json
{"@timestamp":"2026-03-02T10:16:02.115Z","level":"INFO","logger_name":"org.example.web.RequestIdFilter","message":"PATCH /gateway-api/v1/parcels/42/deliver-to-apm -> 400 (38 ms)","requestId":"7c1f0b7e-4f0a-4c51-9f0e-3b1c2d0e9a11"}
{"@timestamp":"2026-03-02T10:16:02.101Z","level":"INFO","logger_name":"org.example.exception.GlobalExceptionHandler","message":"Elutasított kérés: APM_CAPACITY_FULL","requestId":"7c1f0b7e-4f0a-4c51-9f0e-3b1c2d0e9a11"}
{"@timestamp":"2026-03-02T10:20:00.004Z","level":"INFO","logger_name":"org.example.service.ParcelExpiryService","message":"Csomag lejárt (parcelId=17, apmId=3)"}
```

Hibakeresés a `requestId` alapján (a felhasználó a hibaüzenetben kapja):

```bash
docker compose logs gateway parcel-api | grep 7c1f0b7e-4f0a-4c51-9f0e-3b1c2d0e9a11
```

## Health-ellenőrzés

| Végpont | Mit vizsgál | Ki használja |
|---|---|---|
| `parcel-api:8081/actuator/health/liveness` | fut-e a JVM | Docker `HEALTHCHECK` (újraindítás) |
| `parcel-api:8081/actuator/health/readiness` | adatbázis-kapcsolat + alkalmazás kész | gateway readiness, compose `depends_on` |
| `gateway:8082/actuator/health/liveness` | fut-e a gateway | Docker `HEALTHCHECK` |
| `gateway:8082/actuator/health/readiness` | a backend readiness-e (`BackendHealthIndicator`) | üzemeltetés |
| `web` | a Caddy admin API válaszol | Docker `HEALTHCHECK` |

A health végpontok csak a belső hálózaton érhetők el, részletek nélkül (`show-details=never`). A
`web` konténerből (abban van `wget`) lekérdezhetők:

```bash
docker compose exec web wget -qO- http://gateway:8082/actuator/health/readiness
{"status":"UP"}
docker compose exec web wget -qO- http://parcel-api:8081/actuator/info
```

Képernyőkép / kimenet futó rendszerről: [IDE KELL ADAT].

## Metrikák

Prometheus formátum: `/actuator/prometheus` (mindkét Spring szolgáltatás, belső hálózaton).

| Metrika | Forrás | Miért |
|---|---|---|
| Kérésidő (p50/p95) végpontonként | `http_server_requests_seconds` (hisztogram, `uri`, `status` címke) | Q4 teljesítménycél |
| Hibaarány | `http_server_requests_seconds_count{status=~"5.."}` / összes | guardrail (< 1%) |
| Áteresztőképesség | `rate(http_server_requests_seconds_count[5m])` | kapacitástervezés |
| Adatbázis-kapcsolatok | `hikaricp_connections_active`, `…_pending` | I-2 incidens korai jelzése |
| JVM memória | `jvm_memory_used_bytes` | I-1 (OOM) |
| Üzleti: elutasított kiszállítások | `http_server_requests_seconds_count{uri="/api/v1/parcels/{id}/deliver-to-apm",status="400"}` | guardrail |

## Monitoring terv és SLO

- **SLO:** havi 99% rendelkezésre állás (a publikus statisztika végpont 1 perces mintavétellel), p95 < 300 ms, hibaarány < 1%.
- **Bővítés (nincs a compose-ban):** Prometheus + Grafana konténer a belső hálózaton, a fenti metrikákból
  4 paneles dashboard (kérésidő, hibaarány, DB-kapcsolatok, memória) és riasztás (hibaarány > 1% 5 percig,
  readiness DOWN > 2 perc, lemez > 80%). Külső elérhetőség-figyelés: ingyenes uptime-szolgáltatás a publikus végpontra.

## Nyomkövetés

Elosztott tracing (OpenTelemetry) nincs; a kérés-azonosító a gateway és a backend naplóját köti össze
([ADR-0009](../02_architecture/adr/0009-structured-logging-and-request-id.md)).
