# Minőségi jellemzők

| # | Jellemző | Elvárás | Hogyan biztosítjuk | Bizonyíték |
|---|---|---|---|---|
| Q1 | Biztonság | minden védett végpont szerepkörhöz kötött; idegen adat nem érhető el; hibában nincs belső részlet | JWT + DB-ből frissített szerepkör, URL + `@PreAuthorize`, adatszűkítés 404-gyel, egységes hibakezelő | `SecurityIT`, `ParcelScopingIT`, `GlobalExceptionHandlerTest` |
| Q2 | Adatintegritás | automata nem lehet túlfoglalva; szabálytalan állapotváltás nincs | állapotgép, optimista zár, DB CHECK megszorítások | `CapacityIT`, `FlywayMigrationIT.databaseConstraints…`, `ParcelStatusEnumTest` |
| Q3 | Rendelkezésre állás | a backend kiesése ne döntse le a gatewayt; újraindulás után önálló helyreállás | liveness/readiness szétválasztva, `restart: unless-stopped`, Docker healthcheck | `GatewayBackendDownTest` |
| Q4 | Teljesítmény | p95 < 300 ms a csomaglistára 50 párhuzamos felhasználónál (CPX11) | indexek, `open-in-view=false`, lapozott ügyféllista | [performance.md](../04_quality/performance.md) |
| Q5 | Megfigyelhetőség | minden kérés visszakereshető egy azonosítóval a teljes láncon | `X-Request-Id` a gatewaytől a backendig, JSON napló, Prometheus | `RequestIdFilterTest`, `ActuatorIT.requestIdIsEchoed` |
| Q6 | Karbantarthatóság | a változtatás regresszió nélkül szállítható | rétegzett kód, 3 szintű tesztpiramis, lint, lefedettségi küszöb a CI-ban | `.github/workflows/*.yml` |
| Q7 | Telepíthetőség | szűz gépen 15 percen belül fut | egyetlen `docker compose up`, `.env.example` | [README](../../README.md), `system-ci.yml` |
| Q8 | Használhatóság, akadálymentesség | WCAG 2.1 AA kontraszt és billentyűzetes használat | címkézett űrlapok, élő régiók, fókuszkezelés, kontrasztjavítás | `e2e/app.spec.ts` (axe-core) |

## Szcenárió 1 – egyidejű foglalás (Q2)

| Elem | Leírás |
|---|---|
| Forrás | két operátor |
| Stimulus | ugyanabba az automatába, amelyben egyetlen szabad rekesz van, egyszerre küldenek egy-egy csomagot |
| Környezet | normál üzem |
| Artefakt | `ParcelService.deliverParcelToApm`, `apms` tábla |
| Válasz | az egyik kérés sikeres; a másik 409-et kap (2006, „Az adatot időközben más módosította…”), vagy – ha később érkezik – 400-at (2003, „Az automata megtelt”). A foglaltság soha nem lépi túl a kapacitást. |
| Mérőszám | 0 túlfoglalt automata; a DB `ck_apms_load` megszorítás második védelmi vonal |

## Szcenárió 2 – a backend kiesése (Q3)

| Elem | Leírás |
|---|---|
| Forrás | rendszer (a `parcel-api` konténer leáll vagy újraindul) |
| Stimulus | API-kérés érkezik a gatewayhez |
| Környezet | degradált üzem |
| Artefakt | `gateway` |
| Válasz | a gateway 2 s-on belül 502-t ad egységes hibaszerkezetben (9001, „A szolgáltatás átmenetileg nem érhető el…”), belső részlet nélkül; a felület ezt magyar üzenetként mutatja. A gateway readiness DOWN, liveness UP (nem indul újra feleslegesen). A backend visszatérése után külön beavatkozás nélkül helyreáll. |
| Mérőszám | hibaválasz ≤ 2 s (connect timeout); 0 újraindítás a gatewaynél |

## Szcenárió 3 – lassú backend (Q4/Q3)

| Elem | Leírás |
|---|---|
| Forrás | rendszer |
| Stimulus | a backend 15 s-nál tovább nem válaszol |
| Környezet | túlterhelés |
| Artefakt | `gateway` |
| Válasz | 504 (9002) a beállított időkorlát (`GATEWAY_READ_TIMEOUT`) után; a felhasználó „Próbáld újra később” üzenetet lát |
| Mérőszám | válasz ≤ időkorlát + 1 s; tesztelve 0,5 s-os korláttal: `GatewayProxyTest.slowBackend_is504` |
