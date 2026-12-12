# ParcelAPI — User Story-k és Acceptance Criteria-k (v0.2)

> **Történeti dokumentum (v0.2).** Az itt említett Gherkin-fájlok (`tests/acceptance/`) a 2026. novemberi átdolgozáskor megszűntek. A hatályos user story-k, elfogadási kritériumok és a hozzájuk kötött tesztek: [scope_contract.md](../01_product/scope_contract.md).

A story-k INVEST elveket követik: **I**ndependent (egymástól függetlenül szállíthatók),
**N**egotiable (a részletek megbeszélhetők), **V**aluable (felhasználói értéket adnak),
**E**stimable (becsülhető a méretük), **S**mall (kicsik, egy sprintbe férnek), **T**estable
(tesztelhető eredmény).

A `[AUTOMATED]` jelölésű AC-khez Gherkin `.feature` fájl tartozik a `tests/acceptance/`
mappában. A `[UNIT]` jelölésűek a backend service-szintű tesztekkel vannak fedve.

---

## US-01: Bejelentkezés JWT-vel

> Mint felhasználó, szeretnék felhasználónévvel és jelszóval bejelentkezni,
> hogy a rendszer engem azonosítson és csak a saját szerepkörömhöz tartozó
> műveleteket láthassam.

**INVEST checklist**: ✅ Independent · ✅ Negotiable · ✅ Valuable · ✅ Estimable
(kb. 3 óra) · ✅ Small · ✅ Testable

### AC-1.1 — Sikeres bejelentkezés `[UNIT]`
- **Given** egy érvényes felhasználói fiók (`apiuser` / `apipass`)
- **When** POST `/auth/login` a hitelesítő adatokkal
- **Then** a válasz `200 OK`, tartalmaz egy `token`, `username`, `role` mezőt

### AC-1.2 — Hibás jelszó `[UNIT]`
- **Given** érvényes felhasználónév, hibás jelszó
- **When** POST `/auth/login`
- **Then** a válasz `401 Unauthorized`, a token nem kerül kiállításra

### AC-1.3 — Üres bejelentkezési adat `[AUTOMATED]`
- **Given** üres `username` és `password` mezők
- **When** POST `/auth/login`
- **Then** a válasz `400 Bad Request` mezőszintű validációs hibákkal

---

## US-02: Üres állapot megértése

> Mint új operátor, szeretném látni, ha a rendszerben még nincs csomag,
> hogy értsem, mi a következő teendő.

**INVEST**: ✅ minden szempont teljesül.

### AC-2.1 — Üres állapot megjelenítése `[AUTOMATED]`
- **Given** nincs aktív csomag a rendszerben
- **When** megnyitom a Csomagok oldalt
- **Then** látom a "Nincs még csomag" üzenetet
- **And** látom az "Új csomag" gombot (ha jogosult vagyok rá)

---

## US-03: Új csomag rögzítése

> Mint operátor, szeretnék új csomagot rögzíteni feladó, címzett és cél
> automata megadásával, hogy a csomag a rendszerben elinduljon.

**INVEST**: ✅ minden szempont teljesül.

### AC-3.1 — Sikeres létrehozás `[UNIT]`
- **Given** érvényes feladó és címzett email, létező aktív APM ID
- **When** POST `/api/parcels` a kötelező mezőkkel
- **Then** új parcel jön létre `REGISTERED` státusszal
- **And** tracking esemény és audit log keletkezik

### AC-3.2 — Hiányzó mezők `[UNIT]`
- **Given** üres `parcelNumber` vagy hibás email formátum
- **When** POST `/api/parcels`
- **Then** `400 Bad Request`, `fieldErrors` mezőszintű részletekkel

### AC-3.3 — Ugyanaz a feladó és címzett `[UNIT]`
- **Given** sender_email == receiver_email
- **When** POST `/api/parcels`
- **Then** `400 Bad Request` "Sender and receiver cannot be the same" üzenettel

---

## US-04: Csomag kiszállítása automatába

> Mint operátor, szeretnék egy csomagot átadni egy automatának, hogy a
> rendszer pickup kódot generáljon és értesítse a címzettet.

**INVEST**: ✅ minden szempont teljesül.

### AC-4.1 — Sikeres kiszállítás `[UNIT]`
- **Given** egy `REGISTERED` státuszú csomag, és egy aktív APM `capacity > currentLoad` állapotban
- **When** PATCH `/api/parcels/{id}/deliver-to-apm`
- **Then** a csomag `READY_FOR_PICKUP` státuszba kerül, pickup kód generálódik (8 karakter), `pickupDeadline` a deliver-időponttól +3 nap
- **And** APM `currentLoad` eggyel nő, in-app értesítés keletkezik a címzettnek

### AC-4.2 — Telített APM `[UNIT]`
- **Given** egy APM, ahol `currentLoad >= capacity`
- **When** csomagot szeretnének kiszállítani oda
- **Then** `400 Bad Request`, `APM_CAPACITY_FULL` saját kóddal, a csomag státusza nem változik

---

## US-05: Pickup kóddal átvétel

> Mint címzett, szeretnék az átvételi kóddal egyszerűen átvenni a csomagomat,
> hogy ne kelljen sorba állnom vagy adminisztrálnom.

**INVEST**: ✅ minden szempont teljesül.

### AC-5.1 — Sikeres átvétel `[UNIT]`
- **Given** egy `READY_FOR_PICKUP` csomag pickup kóddal és érvényes (jövőbeli) deadline-nal
- **When** PATCH `/api/parcels/{id}/pickup` a helyes pickup kóddal
- **Then** státusz `PICKED_UP`, `pickedUpAt` mezőre `now()`, APM `currentLoad` csökken
- **And** tracking esemény, értesítés a feladónak, audit log

### AC-5.2 — Hibás pickup kód `[UNIT]`
- **Given** egy `READY_FOR_PICKUP` csomag
- **When** PATCH `/api/parcels/{id}/pickup` rossz pickup kóddal
- **Then** `400 Bad Request`, `INVALID_PICKUP_CODE` saját kóddal, státusz változatlan

### AC-5.3 — Lejárt deadline `[UNIT]`
- **Given** egy `READY_FOR_PICKUP` csomag, `pickupDeadline` a múltban
- **When** PATCH `/api/parcels/{id}/pickup`
- **Then** státusz automatikusan `EXPIRED`-re vált, `400 Bad Request` "Pickup deadline already expired" üzenettel

---

## US-06: Új automata felvétele

> Mint adminisztrátor, szeretnék új csomagautomatát felvenni a rendszerbe,
> hogy a hálózat bővíthető legyen.

**INVEST**: ✅ minden szempont teljesül.

### AC-6.1 — Sikeres létrehozás `[UNIT]`
- **Given** érvényes APM kód (`APM-XXX` formátum), név, város, kapacitás 1-1000 között
- **When** POST `/api/apms`
- **Then** új APM jön létre `active=true`, `currentLoad=0`, audit log keletkezik

### AC-6.2 — Duplikált APM kód `[UNIT]`
- **Given** már létező APM kód
- **When** POST `/api/apms` ugyanazzal a kóddal
- **Then** `400 Bad Request` "APM code already exists" üzenettel

---

## US-07: Lejárt csomag auto-expire

> Mint a rendszer, szeretném a lejárt READY_FOR_PICKUP csomagokat automatikusan
> EXPIRED-re állítani, hogy a hálózat ne tartson vissza foglalt fiókhelyeket.

**INVEST**: ✅ Independent, ✅ Testable (megjegyzés: ez nem felhasználói flow,
hanem rendszerszabály, így "Negotiable" csak a triggerelési mechanizmus).

### AC-7.1 — Auto-expire olvasáskor `[UNIT]`
- **Given** legalább egy READY_FOR_PICKUP csomag lejárt deadline-nal
- **When** GET `/api/parcels/all`
- **Then** a lekérdezés előtt a service átállítja a lejártakat EXPIRED-re
- **And** APM `currentLoad` csökken, tracking + audit log keletkezik

---

## Acceptance Tests futtatása

A `.feature` fájlok dokumentálják az automatizált tesztek elvárt viselkedését. A
backend service-szintű unit tesztek (`ParcelServiceTest`, `ApmServiceTest` stb.)
fedik a `[UNIT]` jelzésű AC-ket.

```bash
cd ParcelAPI
mvn test
# A jelentés: target/surefire-reports/*.xml
# Coverage: target/site/jacoco/jacoco.xml (mvn verify után)
```
