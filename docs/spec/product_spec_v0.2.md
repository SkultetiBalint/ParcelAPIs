# ParcelAPI — Termék specifikáció v0.2

> **Történeti dokumentum (v0.2).** A „Kapcsolódó dokumentumok” között szereplő `docs/architecture/adr/` és `tests/acceptance/` a 2026. novemberi átdolgozáskor megszűnt; a döntések ma a `docs/02_architecture/adr/` mappában, az elfogadási kritériumok és tesztek a [scope_contract.md](../01_product/scope_contract.md) fájlban vannak.

| Mező | Érték |
|---|---|
| Verzió | 0.2 |
| Dátum | 2026-05-03 |
| Szerző | Skulteti Bálint |
| Státusz | Aktív (sprint v0.2 zárása) |
| Előző verzió | v0.1 (kezdeti POC) |

## Cél

A ParcelAPI egy nyílt forráskódú, on-prem telepíthető csomagautomata-kezelő
rendszer kis és közepes magyar logisztikai szolgáltatóknak. A v0.2 kiadás
fókusza: a **csomag teljes életciklusának nyomon követése egy felületen**
(rögzítés → automatába kihelyezés → átvétel pickup kóddal), valamint az
**operatív áttekintés** — egyetlen dashboardon látszik, mely automaták
közelítik a kapacitásukat. A felhasználó (operátor) így 30 másodpercen belül
új csomagot rögzíthet és 3 kattintással meg tudja jelölni, melyik automatába
került.

## Scope (In / Out)

### In — ami v0.2-ben benne van

- Felhasználó hitelesítés JWT-vel (3 demo user: ADMIN, OPERATOR, CLIENT)
- Csomag CRUD: létrehozás, listázás, részletek, kiszállítás automatába, átvétel pickup kóddal
- Automata (APM) felvétele, listázás, aktív/inaktív váltás, kapacitás-vizualizáció
- Ügyfél (client) felvétele és szerepkör módosítása
- Tracking események idősorrendben minden csomaghoz
- Audit napló minden módosító műveletről
- In-app értesítések ügyfeleknek
- Aggregált dashboard: 14 napos forgalom, top kihasználtság, állapot-lebontás
- OpenAPI / Swagger UI dokumentáció a `/swagger-ui.html`-en
- Egységes hibaformátum (httpStatusCode, ownStatusCode, message, fieldErrors) magyar üzenetekkel
- Auto-expire: lejárt READY_FOR_PICKUP csomagok automatikus átállítása EXPIRED-re

### Out — ami v0.2-ben NEM része

- Email / SMS valódi kiküldése (csak in-app)
- Webshop integráció (WooCommerce, Shopify)
- Mobil natív alkalmazás (csak responsive web)
- Többnyelvűség (csak magyar — i18n későbbi sprintbe)
- 2FA (kétfaktoros authentikáció)
- Production deploy CI/CD pipeline-nal
- Stripe / fizetés
- Külső szolgáltatók (Foxpost, Packeta) közvetlen integrációja
- Bulk műveletek (CSV import, tömeges státuszváltás)

## User Story térkép

| ID | Cím | Persona | Prioritás |
|---|---|---|---|
| US-01 | Bejelentkezés JWT-vel | bárki | MUST |
| US-02 | Üres állapot megértése | minden user | MUST |
| US-03 | Új csomag rögzítése | operátor | MUST |
| US-04 | Csomag kiszállítása automatába | operátor | MUST |
| US-05 | Pickup kóddal átvétel | címzett | MUST |
| US-06 | Új automata létrehozása | admin | MUST |
| US-07 | Automata aktív/inaktív váltása | admin | SHOULD |
| US-08 | Dashboard áttekintés | bárki hitelesített | MUST |
| US-09 | Lejárt csomag megfelelő kezelése | rendszer | MUST |

A részletes story-k és AC-k a `docs/spec/user_stories.md` fájlban. Lent
csak a kritikus AC-k szerepelnek.

## NFR — nem-funkcionális követelmények (mérhető)

| ID | Követelmény | Mérési mód | Cél |
|---|---|---|---|
| NFR-1 | API válaszidő | DevTools Network (avg) a `/api/parcels/all`-on | < 500 ms 100 csomagig |
| NFR-2 | Smoke pass arány | `scripts/smoke.yaml` 10 futása alatt | ≥ 95% |
| NFR-3 | Backend test coverage (line) | JaCoCo `target/site/jacoco/jacoco.xml` | ≥ 60% a service rétegen |
| NFR-4 | Hibaválasz konzisztencia | minden 4xx/5xx tartalmaz `httpStatusCode`, `message`, `path` | 100% |
| NFR-5 | Auth válasz idő | login endpoint válaszideje | < 1.0 s |

## Fő AC-k (Given–When–Then)

### AC-1 — Üres állapot a csomag listán
**Given** újonnan létrehozott rendszer, nincs felvett csomag
**When** a hitelesített felhasználó megnyitja a `/parcels` oldalt
**Then** látja a "Nincs még csomag" üzenetet és (operátorként) az "Új csomag" gombot.

### AC-2 — Sikeres pickup érvényes kóddal
**Given** egy READY_FOR_PICKUP csomag pickup kóddal és érvényes pickup_deadline-nal
**When** az átvevő beírja a helyes pickup kódot az "Átvétel rögzítése" panelbe
**Then** a csomag státusza PICKED_UP-ra vált, az APM `currentLoad` csökken, tracking esemény és értesítés keletkezik, és a frontend toast megerősítést mutat.

### AC-3 — Hibás pickup kód
**Given** egy READY_FOR_PICKUP csomag
**When** az átvevő rossz pickup kódot ad meg
**Then** a backend 400 Bad Request-et ad vissza `INVALID_PICKUP_CODE` saját hibakóddal, a frontend pedig "Az átvétel nem sikerült — Invalid pickup code" toast-tal jelez. A csomag státusza nem változik.

### AC-4 — Lejárt csomag automatikusan EXPIRED
**Given** egy READY_FOR_PICKUP csomag, melynek `pickup_deadline`-ja a múltban van
**When** bárki listázza a csomagokat (`GET /api/parcels/all`)
**Then** a service automatikusan átállítja a státuszt EXPIRED-re, csökkenti az APM kihasználtságát, létrehoz egy `EXPIRED` tracking eseményt és audit naplót, majd a frontend a frissített állapotot mutatja.

## Definíció: "Kész" (Definition of Done)

Egy user story akkor kész, ha:

1. A backend végpont implementálva, validációs szabályokkal
2. A frontend megjeleníti és kezeli (loading state + error state)
3. Legalább egy unit vagy integráció teszt fedi
4. A `GlobalExceptionHandler` egységes hibaformátumot ad
5. Az audit napló rögzíti a műveletet (módosító esetén)
6. A magyar fordítás teljes (UI + hibaüzenetek)
7. Manuálisan tesztelve böngészőben

## Kapcsolódó dokumentumok

- `docs/prd.yaml` — magasabb szintű PRD
- `docs/spec/user_stories.md` — részletes user story-k AC-vel
- `docs/architecture/adr/` — architektúra döntések
- `tests/acceptance/*.feature` — Gherkin AC tesztek
