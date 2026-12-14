# ADR-0009 – Strukturált naplózás, kérés-azonosító, Actuator és Prometheus

| Mező | Érték |
|---|---|
| Dátum | 2026-11-13 |
| Státusz | Elfogadva |
| Döntéshozó | Skulteti Bálint |

## Kontextus

A naplók egy része a repóban volt (`logs/`), személyes adatot (e-mail, név) is naplózott, és egy hibát
nem lehetett a felhasználó jelzéséből visszakeresni.

## Döntés

- Kérés-azonosító (`X-Request-Id`): a gateway átveszi (ha biztonságos formátumú) vagy generálja,
  továbbadja a backendnek, mindkettő a napló minden sorába (MDC) és a válaszfejlécbe teszi; minden
  hibaválasz `requestId` mezőt tartalmaz.
- Konténerben JSON (logstash) formátumú napló stdout-ra (`LOGGING_STRUCTURED_FORMAT_CONSOLE=logstash`),
  fejlesztéskor olvasható szöveg. Fájlba nem naplóz a rendszer; a Docker naplóforgatás (10 MB × 3) korlátoz.
- Személyes adat (név, e-mail, jelszó, token, átvételi kód) nem kerül a naplóba – csak azonosítók.
- Actuator: `health` (liveness/readiness), `info`, `prometheus`; részletek nélkül, csak a belső hálózaton.

## Alternatívák

1. **Teljes elosztott nyomkövetés (OpenTelemetry + Jaeger)** – gazdagabb, de két szolgáltatáshoz és egy VM-hez
   aránytalan; a kérés-azonosító a lényeges igényt (visszakereshetőség) lefedi.
2. **Fájlba naplózás (logback rolling file)** – megszokott, de konténerben a stdout a szabványos.
3. **ELK/Loki központi naplógyűjtés** – későbbi lépés; a JSON formátum ezt előkészíti.

## Következmények

- \+ Egy felhasználói hibajelzés (kérésazonosító) alapján a teljes lánc naplója visszakereshető.
- \+ Nincs személyes adat a naplóban.
- − Metrikagyűjtő (Prometheus szerver) nincs a compose-ban; a végpont kész, a gyűjtés a runbook szerint adható hozzá.

## Ellenőrzés

`RequestIdFilterTest` (generálás, átvétel, naplóinjekció elleni szűrés), `ActuatorIT` (health, info,
prometheus, más végpont nem elérhető, azonosító visszaadása), `GatewayProxyTest` (az azonosító eljut a
backendhez), naplóminták: [observability.md](../../05_security_ops/observability.md).
