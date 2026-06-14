# Definition of Ready (DoR) és Definition of Done (DoD)

Ez a dokumentum rögzíti, mikor mondható egy story **kezdhetőnek** (DoR) és mikor
**késznek** (DoD). A két állapot biztosítja, hogy ne kerüljünk "félig kész"
helyzetbe.

## Definition of Ready (DoR)

Egy user story akkor mehet sprintbe, ha:

- [ ] **INVEST-kompatibilis**: Independent, Negotiable, Valuable, Estimable, Small, Testable
- [ ] **Story formátum**: "Mint <persona>, szeretnék <cél>, hogy <érték>"
- [ ] **AC megfogalmazva** Given–When–Then formában (legalább 2 AC)
- [ ] **Állapotok definiálva**: legalább a normál, üres és hibaesetek
- [ ] **Persona azonosítva** (`docs/prd.yaml` `target_audience` alapján)
- [ ] **Adatigény tisztázva**: milyen mezők, validációs szabályok kellenek
- [ ] **Becsült méret** (kis / közepes / nagy)
- [ ] **Külső függőség nincs**, vagy ha van, ütemezve
- [ ] **Nem ütközik** futó storyval (mocking / merge konfliktus szempontból)

## Definition of Done (DoD)

Egy story akkor "kész", ha az ALÁBBI MIND teljesül:

### Kód

- [ ] Backend végpont implementálva, validációs szabályokkal (Bean Validation)
- [ ] Frontend megjeleníti és kezeli (loading + error state)
- [ ] A `GlobalExceptionHandler` egységes magyar hibaüzenetet ad
- [ ] Audit napló rögzíti a műveletet (módosító esetén)

### Teszt

- [ ] **Unit tesztek zöldek** a service rétegen
- [ ] **AC tesztek zöldek**: `mvn test` 0 failure / 0 error
- [ ] **Coverage**: line coverage ≥ 60% a változott modulon (JaCoCo)
- [ ] **Smoke zöld** (`scripts/smoke.sh` 5/5)

### Dokumentáció

- [ ] **ADR frissítve**, ha új technikai döntés született
- [ ] **Trace tábla aktualizálva** (`docs/traceability.md`) — story → AC → teszt → kód
- [ ] **OpenAPI annotáció** új végponton (Swagger UI-ban látszik)
- [ ] **README** frissítve, ha új setup-lépés kell

### Code review

- [ ] **PR megnyitva** GitHub-on
- [ ] **PR leírás** tartalmazza a story azonosítóját + screenshot/GIF a UI-ról
- [ ] **CI zöld** (build + test + coverage check)
- [ ] **Kézi smoke** review lokálisan vagy preview környezetben
- [ ] **Második pár szem** code review (vagy szakdolgozat esetén: önreview min. 24 óra elteltével)

### Magyar nyelv

- [ ] UI minden eleme magyar
- [ ] Hibaüzenetek magyarul + felhasználónak érthető megfogalmazással
- [ ] Új fogalmak konzisztensek a meglévő terminológiával

## Megjegyzések

- A "PR + screenshot/GIF" kötelezettség egy szakdolgozati projektben is hasznos
  — a védés napján bizonyíthatóvá teszi a fejlődést.
- A `coverage ≥ 60%` egy soft floor; a JaCoCo plugin (`pom.xml`-ben) `0.50`-en
  fail-elteti a build-et — ez egy harder floor, ami megakadályozza a
  regressziót.
- Az `audit napló` követelmény GDPR-szempontból is hasznos: minden módosító
  művelet visszakövethető.

## Sablon új story PR leíráshoz

```markdown
## Story
US-XX — <story cím>

## AC-k
- [x] AC-X.1: <leírás>
- [x] AC-X.2: <leírás>

## Implementáció
Backend: `org.example.service.XService`
Frontend: `src/app/pages/x-page.component.ts`

## Tesztek
- `XServiceTest` (3 új)
- `tests/acceptance/x.feature` (1 új scenario)

## Screenshots
[normál állapot] [üres állapot] [hibaeset]

## Trace tábla
Frissítve: `docs/traceability.md` US-XX sorral.
```
