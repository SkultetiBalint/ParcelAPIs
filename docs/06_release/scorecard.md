# Önértékelés (100 pontos scorecard, v1.2 6.2–6.3. pont)

> **Tervezet.** A státuszokat a repó 2026-12-14-i állapota alapján az MI-asszisztens javasolta
> (lásd [prompt_log.md](../07_ai/prompt_log.md)); a végleges önértékelés a hallgatóé, a leadás előtt
> át kell nézni. Státusz: 0 = nincs, 0,5 = részben kész (hiányzik a bizonyíték vagy nem stabil),
> 1 = kész (bizonyíték linkelve). Pont = súly × státusz.

## Kapufeltételek (6.2)

| Kapu | Státusz | Bizonyíték | Megjegyzés |
|---|---|---|---|
| Futtathatóság: a quickstart alapján indul | Igen (gépi próba tiszta gépen) | [README](../../README.md#gyorsindítás-kb-10-perc), [system-ci](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526342) | emberi, szűz gépes próba még nem volt ([V-16](../07_ai/verification_log.md)) |
| CI zöld a main ágon | Igen | [Backend CI](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526340), [Frontend CI](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526460), [Rendszerteszt + Trivy](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526342) | `main` @ `ed280f1`, 2026-12-14 |
| Nincs titok a repóban | Igen (kézi audit) | `.env.example`, `.gitignore`, Trivy secret-scan a `system-ci.yml`-ben | Trivy első futása (2026-12-12): titok 0 – [verification_log V-24](../07_ai/verification_log.md) |
| Legalább 30 automata teszt | Igen | [test_report.md](../04_quality/test_report.md): 308 teszteset + 15 füstteszt-ellenőrzés | – |
| AI átláthatóság | Igen | [07_ai](../07_ai/) | – |

## A) Product és scope – 12 pont

| Súly | Követelmény | Státusz | Pont | Bizonyíték |
|---|---|---|---|---|
| 2 | Vision: persona, értékajánlat, non-goals, kockázatok | 1 | 2 | [vision.md](../01_product/vision.md) |
| 2 | Scope contract: MVP story-k + elfogadási kritériumok | 1 | 2 | [scope_contract.md](../01_product/scope_contract.md) |
| 2 | Capability map 6+ képességgel, státusszal, bizonyítékkal | 1 | 2 | [capability_map.md](../01_product/capability_map.md) (13 képesség) |
| 2 | UX flow-k + hiba- és üres állapotok | 1 | 2 | [ux/journeys.md](../ux/journeys.md), [ux/screens.md](../ux/screens.md) |
| 2 | Mérőszámok: mit és miért | 1 | 2 | [metrics.md](../01_product/metrics.md) |
| 2 | Ismert korlátok + roadmap | 1 | 2 | [tech_debt.md](../02_architecture/tech_debt.md) |
| | **Összesen** | | **12** | |

## B) Képesség-szélesség – 10 pont

| Súly | Követelmény | Státusz | Pont | Bizonyíték |
|---|---|---|---|---|
| 2 | 6+ képesség, ebből 3+ termékesítő | 1 | 2 | [capability_map.md](../01_product/capability_map.md) (7 termékesítő) |
| 2 | Minden kész képességhez bizonyíték | 1 | 2 | ugyanott, „Bizonyíték” oszlop |
| 2 | Minden kész képességhez teszt | 1 | 2 | ugyanott, „Teszt” oszlop |
| 2 | Hibák és edge case-ek képességszinten | 1 | 2 | [ux/journeys.md](../ux/journeys.md#hibahelyzetek) (H1–H10) |
| 2 | Planned/Partial őszintén jelölve | 1 | 2 | pl. e-mail értesítés: Planned |
| | **Összesen** | | **10** | |

## C) Architektúra és döntések – 13 pont

| Súly | Követelmény | Státusz | Pont | Bizonyíték |
|---|---|---|---|---|
| 3 | C4 Context + Container | 1 | 3 | [c4_context_container.md](../02_architecture/c4_context_container.md) |
| 3 | Komponensnézet | 1 | 3 | [c4_component.md](../02_architecture/c4_component.md) |
| 3 | Legalább 8 ADR | 1 | 3 | [adr/](../02_architecture/adr/) (11 ADR) |
| 2 | Quality attributes + 2 szcenárió | 1 | 2 | [quality_attributes.md](../02_architecture/quality_attributes.md) (3 szcenárió) |
| 2 | Telepítési nézet | 1 | 2 | [c4_context_container.md](../02_architecture/c4_context_container.md#3-telepítési-nézet) |
| | **Összesen** | | **13** | |

## D) Engineering minőség – 15 pont

| Súly | Követelmény | Státusz | Pont | Bizonyíték |
|---|---|---|---|---|
| 3 | Moduláris kódszerkezet, rétegek | 1 | 3 | [c4_component.md](../02_architecture/c4_component.md#rétegszabályok) |
| 3 | Egységes hibakezelés + validáció | 1 | 3 | [error_handling.md](../03_design/error_handling.md), `GlobalExceptionHandlerTest` |
| 2 | Konfiguráció és környezetek, validáció induláskor | 1 | 2 | `.env.example`, [deploy_runbook.md](../05_security_ops/deploy_runbook.md#konfiguráció-és-titkok) |
| 3 | Teljesítmény-baseline + egy szűk keresztmetszet mérése | 1 | 3 | [performance.md](../04_quality/performance.md): k6 a CI-ban ([futás](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48981045236)), csomaglista p95 11,9 ms; szűk keresztmetszet: a lapozás nélküli csomaglista |
| 2 | Statikus kapuk (lint) a CI-ban | 1 | 2 | Checkstyle, ESLint a workflow-kban; zöld: [Backend CI](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48970795610), [Frontend CI](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48970795601) |
| 2 | Reszponzivitás és a11y minimum | 1 | 2 | [ux/design_system.md](../ux/design_system.md), axe-core E2E |
| | **Összesen** | | **15** | |

## E) Tesztelés és minőségi kapuk – 15 pont

| Súly | Követelmény | Státusz | Pont | Bizonyíték |
|---|---|---|---|---|
| 2 | Tesztstratégia és tesztjelentés | 1 | 2 | [test_strategy.md](../04_quality/test_strategy.md), [test_report.md](../04_quality/test_report.md) |
| 4 | 30+ teszt értelmes mixben, 5+ negatív | 1 | 4 | [test_report.md](../04_quality/test_report.md) |
| 3 | CI gating, a main ág zöld | 1 | 3 | PR-alapú merge, a `main` zöld: [Rendszerteszt + Trivy](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48970795625); a piros futásokból tanultak: [V-23, V-24](../07_ai/verification_log.md) |
| 2 | Integrációs tesztek valós függőséggel | 1 | 2 | Testcontainers + PostgreSQL 16 (`*IT.java`) |
| 2 | E2E/contract a fő folyamatra | 1 | 2 | `e2e/app.spec.ts`, `ContractIT` |
| 2 | Plusz minőségi teszt (security, a11y) | 1 | 2 | `SecurityIT`, `ParcelScopingIT`, axe-core |
| | **Összesen** | | **15** | |

## F) DevOps és üzemeltetés – 15 pont

| Súly | Követelmény | Státusz | Pont | Bizonyíték |
|---|---|---|---|---|
| 3 | Teljes CI-pipeline (build, lint, teszt, artifact) | 1 | 3 | `.github/workflows/`; zöld futások: [Backend](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526340), [Frontend](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526460), [Rendszer](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526342) |
| 2 | Reprodukálható build (lockfile, konténer) | 1 | 2 | `package-lock.json`, Maven wrapper, többlépcsős Dockerfile-ok |
| 3 | Deploy-leírás és környezetek | 1 | 3 | [deploy_runbook.md](../05_security_ops/deploy_runbook.md) |
| 2 | Rollback-terv leírva és kipróbálva | 1 | 2 | [deploy_runbook.md](../05_security_ops/deploy_runbook.md#mentés-és-visszaállítás); visszaállítási próba a CI-ban: [restore-ci](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49252265119) ([V-26](../07_ai/verification_log.md)) |
| 3 | Observability: strukturált napló, health, 3 metrika | 1 | 3 | [observability.md](../05_security_ops/observability.md), `ActuatorIT` |
| 2 | Runbook: 2+ incidens | 1 | 2 | [deploy_runbook.md](../05_security_ops/deploy_runbook.md#incidensek) (4 incidens) |
| | **Összesen** | | **15** | |

## G) Security, privacy, licenc – 10 pont

| Súly | Követelmény | Státusz | Pont | Bizonyíték |
|---|---|---|---|---|
| 3 | Fenyegetésmodell 6+ tétellel, beépített mitigációkkal | 1 | 3 | [threat_model.md](../05_security_ops/threat_model.md) (11 tétel) |
| 2 | Titokkezelés + scan-bizonyíték | 1 | 2 | `.env.example`; Trivy secret-scan: 0 találat ([futás](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48970795625)) |
| 2 | AuthN/AuthZ dokumentálva és tesztelve | 1 | 2 | [api.md](../03_design/api.md#jogosultsági-mátrix), `SecurityIT` (27 eset) |
| 2 | Függőség-sérülékenység ellenőrzés + kezelési terv | 1 | 2 | Trivy, Dependabot beállítva; az első futás (2026-12-12) 6 HIGH függőség- és 1 Dockerfile-találatot adott, javítva (Spring Boot 3.5.16, pgjdbc 42.7.15, nem root web-konténer) – [V-24](../07_ai/verification_log.md); zöld: [futás](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48970795625) |
| 1 | Privacy és licenc | 0,5 | 0,5 | [privacy_licensing.md](../05_security_ops/privacy_licensing.md) – a projekt saját licence még nincs kiválasztva |
| | **Összesen** | | **9,5** | |

## H) AI engineering érettség – 10 pont

| Súly | Követelmény | Státusz | Pont | Bizonyíték |
|---|---|---|---|---|
| 2 | AI manifest | 1 | 2 | [ai_manifest.md](../07_ai/ai_manifest.md) |
| 2 | Prompt log (10–20) | 1 | 2 | [prompt_log.md](../07_ai/prompt_log.md) |
| 3 | Verification log (10+, ebből 3+ teszttel, 2+ méréssel) | 1 | 3 | [verification_log.md](../07_ai/verification_log.md) |
| 2 | AI-kód csak teszt + review után a main ágra, checklist | 1 | 2 | [dor_dod.md](../process/dor_dod.md#ágkezelés-és-kiadás) |
| 1 | Tanulságok, guardrailek | 1 | 1 | [ai_manifest.md](../07_ai/ai_manifest.md#kockázatok-és-kezelésük), a verification log FAIL-tételei |
| | **Összesen** | | **10** | |

## Bónusz – 10 pont

| Súly | Követelmény | Státusz | Pont | Bizonyíték |
|---|---|---|---|---|
| 2 | Feature flag / konfigurációs kapcsoló | 0,5 | 1 | profilok (`demo`/`prod`), `APP_SCHEDULING_ENABLED` |
| 2 | Resilience-minta | 1 | 2 | gateway időkorlát/502/504, readiness, optimista zár |
| 2 | Akadálymentesség extra | 1 | 2 | axe-core minden oldalon, billentyűzetes kezelés |
| 2 | Rate limiting / visszaélés elleni védelem | 1 | 2 | `LoginRateLimiter`, méretkorlát |
| 2 | Post-mortem egy valós hibáról | 1 | 2 | [verification_log.md](../07_ai/verification_log.md) V-17 (CORS 403; a javítást a CI füsttesztje igazolja), V-23 (piros CI az első feltöltés után) |
| | **Összesen** | | **9** | |

## Összesítés

| Terület | Max. | Javasolt |
|---|---|---|
| A) Product és scope | 12 | 12 |
| B) Képesség-szélesség | 10 | 10 |
| C) Architektúra és döntések | 13 | 13 |
| D) Engineering minőség | 15 | 15 |
| E) Tesztelés és minőségi kapuk | 15 | 15 |
| F) DevOps és üzemeltetés | 15 | 15 |
| G) Security, privacy, licenc | 10 | 9,5 |
| H) AI engineering érettség | 10 | 10 |
| **Összesen** | **100** | **99,5** (+ 9 bónusz) |

Ami a pontszámot még emeli: a licenc kiválasztása (G: +0,5).

## Önértékelés kategóriánként (v1.2 4.5. pont)

| Kategória | Önpont | Indoklás | Mit csinálnék még +10 órában? |
|---|---|---|---|
| A) Product és scope | 12 / 12 | A persona, a probléma, az MVP-story-k elfogadási kritériumokkal, a non-goals és a metrikák interjúkra épülnek. | Egyhetes pilot egy valós telephellyel, és a North Star mérése az auditnaplóból. |
| B) Képesség-szélesség | 10 / 10 | 13 képesség (7 felhasználói érték, 6 termékminőségi), mindegyik „Done” mellett bizonyíték és teszt. | Az e-mail-értesítés (Planned) megvalósítása SMTP-csatornával. |
| C) Architektúra és döntések | 13 / 13 | C4 Context, Container, Component és telepítési nézet, 11 ADR alternatívákkal és ellenőrzéssel, 3 minőségi szcenárió mérőszámmal. | ADR a csomaglista lapozásáról és az azonosító alapú ügyfélhivatkozás migrációjáról. |
| D) Engineering minőség | 15 / 15 | Rétegzett kód, egységes hibamodell, környezeti változós konfiguráció, kérés-azonosítós napló, mért teljesítmény. | A mérésben leglassabbnak bizonyult csomaglista szerveroldali lapozása. |
| E) Tesztelés és minőségi kapuk | 15 / 15 | 308 automata teszt (unit, integráció, contract, E2E, a11y), kötelező CI-kapuk, regressziós tesztek a talált hibákra. | Valódi backenddel futó E2E a fő folyamatra, és párhuzamossági teszt az optimista zárolásra. |
| F) DevOps és üzemeltetés | 15 / 15 | Runbook négy incidenssel, rollback, mentés és visszaállítás szkripttel, a visszaállítás a CI-ban kipróbálva, health, metrikák, SLO. | Staging környezet és éles próbatelepítés; Prometheus és Grafana a compose-ban. |
| G) Security, privacy, licenc | 9,5 / 10 | Fenyegetésmodell 11 tétellel és tesztekkel, adatkezelési leírás, Trivy és Dependabot; saját licenc még nincs. | Licenc kiválasztása, kétfaktoros belépés az adminisztrátornak, próbálkozási korlát az átvételre. |
| H) AI engineering érettség | 10 / 10 | AI manifest, 20 prompt, 27 verifikáció kockázattal, teszttel és méréssel; az MI hibái is dokumentáltak. | Egy-egy kritikus prompt megismétlése másik modellel, az eredmények összevetésével. |
| Bónusz | 9 / 10 | Rate limiting, resilience-minta, akadálymentesség, post-mortem; a funkciókapcsoló csak profil szintű. | Valódi funkciókapcsoló (pl. az ügyfél önkiszolgáló átvétele ki- és bekapcsolható). |

## Ellenőrzőlista a leadás előtt

- [x] A CI utolsó futása a main ágon zöld – [Backend](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526340), [Frontend](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526460), [Rendszer + Trivy](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526342) (2026-12-14)
- [x] A `test_report.md` backend sorai kitöltve a `mvnw verify` kimenetéből (2026-11-14)
- [x] A `performance.md` mérése elvégezve (CI, 2026-12-12)
- [x] A `docs/ux/screenshots` forrása (álszerver, rögzített óra) a [docs/ux/README.md](../ux/README.md#a-képernyőképekről)-ben leírva
- [ ] `git tag v1.0.0` és `CHANGELOG.md` frissítve; a tag commit-azonosítója a dolgozat elektronikus mellékletében
- [ ] A fenti státuszok átnézve, a végleges pontszám rögzítve
- [x] Nincs `[IDE KELL ADAT]` jelölés a repó dokumentumaiban (a szakdolgozatban még a hallgató saját adatai hiányoznak: feladatkiírás, motiváció, MI-fejezet, dátumok, commit-azonosító)
