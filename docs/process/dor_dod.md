# Definition of Ready (DoR) és Definition of Done (DoD)

Ez a dokumentum rögzíti, mikor mondható egy story **kezdhetőnek** (DoR) és mikor
**késznek** (DoD). A két állapot biztosítja, hogy egy story ne kerüljön "félig kész"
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
- [ ] **AC tesztek zöldek**: `./mvnw verify` (egység + integráció + contract) 0 failure / 0 error
- [ ] **Coverage**: a lefedettségi küszöbök teljesülnek (JaCoCo: backend ≥ 70%, gateway ≥ 80%; Vitest: ≥ 70%)
- [ ] **Smoke zöld** (`scripts/smoke.sh`: 15 sikeres, 0 hibás)

### Dokumentáció

- [ ] **ADR frissítve**, ha új technikai döntés született
- [ ] **Trace tábla aktualizálva** ([scope_contract.md](../01_product/scope_contract.md) „Teszt” oszlopa) — story → AC → teszt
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
- A lefedettségi küszöböket a build kényszeríti ki (JaCoCo a `pom.xml`-ekben: backend 70%, gateway 80%;
  Vitest: 70%); a küszöb alatt a build és a CI elbukik, így a lefedettség nem csökkenhet észrevétlenül.
- Az `audit napló` követelmény GDPR-szempontból is hasznos: minden módosító
  művelet visszakövethető.

## Ágkezelés és kiadás

Ez a szakasz a v1.0.0 kiadás előkészítésétől érvényes. A repó korábbi története (az első négy commit,
2026 tavaszán, ebből kettő tömeges feltöltés) nem lett utólag átírva.

**Beadott állapot.** A szakdolgozathoz beadott változat a `main` ág `v1.0.0` címkéje (tag). A címkéhez
tartozó commit-azonosító a dolgozat „Elektronikus melléklet” részébe kerül
(`git rev-list -n 1 v1.0.0`). A címke nem mozdul el, ezért külön kiadási ág nem szükséges.

**Munkamenet.**

1. Minden változtatás külön ágon készül a `main`-ből: `fejlesztes/…` (funkció), `javitas/…` (hibajavítás),
   `docs/…` (dokumentáció).
2. Kis, beszédes commitok, a [Conventional Commits](https://www.conventionalcommits.org/) előtagjaival
   (`feat`, `fix`, `docs`, `test`, `ci`, `chore`), magyar leírással.
3. Pull request a `main` ágba; a leírás a lenti sablont követi. A beolvasztás feltétele a zöld CI
   (`backend-ci`, `frontend-ci`, `system-ci`, `terraform`, `perf-ci`, `restore-ci` – amelyik az érintett útvonalak miatt lefut).
4. Beolvasztás „merge commit” módon, hogy a PR commitjai megmaradjanak a történetben.
5. Ha a GitHub-csomag engedi, a `main` ágra ágvédelmi szabály: kötelező PR és kötelező
   „docker compose + füstteszt” ellenőrzés (ez minden PR-on lefut; az útvonalszűrős munkafolyamatokat nem
   érdemes kötelezővé tenni, mert azokon a PR-okon, amelyek nem érintik őket, nem futnak le).

**MI által írt kód beolvasztása** – a PR csak akkor olvasztható be, ha:

- [ ] a hallgató a változtatást átnézte, és el tudja magyarázni;
- [ ] helyben lefordul, és a tesztek zöldek;
- [ ] az új vagy megváltozott viselkedéshez teszt tartozik;
- [ ] a [prompt_log.md](../07_ai/prompt_log.md) és szükség esetén a [verification_log.md](../07_ai/verification_log.md) frissült;
- [ ] a CI zöld a PR-on.

**Kiadás.** `CHANGELOG.md` frissítése (dátummal) egy PR-ban, beolvasztás után
`git tag -a vX.Y.Z -m "…"` és `git push origin vX.Y.Z`. Az éles telepítés a címkét telepíti
([deploy_runbook.md](../05_security_ops/deploy_runbook.md)).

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
- `x-page.component.spec.ts` (komponensteszt), ha a fő flow érinti: `e2e/app.spec.ts`

## Screenshots
[normál állapot] [üres állapot] [hibaeset]

## Trace tábla
Frissítve: `docs/01_product/scope_contract.md` US-XX sora (elfogadási kritérium → teszt).
```
