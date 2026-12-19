# Megfigyelhetőség

## Naplózás

| Szempont | Megoldás |
|---|---|
| Formátum | konténerben JSON (Spring Boot `logstash` formátum, `LOG_FORMAT=logstash`); fejlesztéskor olvasható szöveg |
| Kérés-azonosító | `X-Request-Id`: a gateway generálja vagy átveszi (biztonságos formátum esetén), továbbadja; mindkét szolgáltatás minden sorában `requestId` mező; a válaszfejlécben és minden hibaválaszban is |
| Szintek | `INFO`: hozzáférési napló (gateway), üzleti események (csomag lejárt, sikeres/sikertelen bejelentkezés), 4xx hibák kóddal; `WARN`: adatintegritási hiba, backend időtúllépés; `ERROR`: váratlan kivétel teljes stack trace-szel, backend nem elérhető |
| Mit NEM naplóz a rendszer | jelszó, token, átvételi kód, név, e-mail, telefonszám, cím, kéréstörzs, lekérdezési paraméterek, IP-cím |
| Hol | `docker compose logs <szolgáltatás>`; Docker naplóforgatás 10 MB × 3 / konténer |

Valós naplóminta a `main` ág rendszertesztjéből (CI, 2026-12-14, [system-ci futás](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526342)). A füstteszt
egy nem létező csomagot kér le; a backend és a gateway sora ugyanazt a `requestId`-t viseli (a mezőnevek
a Spring Boot logstash formátumát követik):

```json
{"@timestamp":"2026-12-14T09:25:25.554171719Z","@version":"1","message":"Nem található: PARCEL_NOT_FOUND","logger_name":"org.example.exception.GlobalExceptionHandler","thread_name":"http-nio-8081-exec-10","level":"INFO","level_value":20000,"requestId":"493546dd-a0ae-4f9e-9d2e-baeaee6ca530"}
{"@timestamp":"2026-12-14T09:25:25.56007152Z","@version":"1","message":"GET /gateway-api/v1/parcels/999999999 -> 404 (27 ms)","logger_name":"org.example.web.RequestIdFilter","thread_name":"http-nio-8082-exec-10","level":"INFO","level_value":20000,"requestId":"493546dd-a0ae-4f9e-9d2e-baeaee6ca530"}
```

Hibakeresés a `requestId` alapján (5xx hibánál a felhasználó a hibaüzenetben megkapja az első 8 karakterét, az is elég a kereséshez):

```bash
docker compose logs gateway parcel-api | grep 493546dd-a0ae-4f9e-9d2e-baeaee6ca530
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

Kimenet futó rendszerről (ugyanabból a CI-futásból: `docker compose ps`, valamint a fenti két parancs):

```text
db: Up 38 seconds (healthy)
gateway: Up 22 seconds (healthy)
parcel-api: Up 32 seconds (healthy)
web: Up 16 seconds (healthy)

gateway readiness: {"status":"UP"}
parcel-api info:   {"app":{"name":"ParcelAPI","version":"1.0.0"}}
```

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
