# ParcelAPI – dokumentáció

A dokumentáció a kóddal együtt, verziókezelve él (Docs-as-Code). Minden állítás mellett
ott a bizonyíték helye (teszt, CI-futás, képernyőkép, mérés). Ami még hiányzik vagy nem
készült el, az az adott dokumentum „Ismert hiányosságok” (vagy maradó kockázat) részében szerepel.

| Szakasz | Dokumentum | Tartalom |
|---|---|---|
| Belépési pont | [../README.md](../README.md) | indítás 15 percen belül, parancsok, konfiguráció, hibaelhárítás |
| 01 Termék | [vision.md](01_product/vision.md) | probléma, persona, értékajánlat, non-goals, kockázatok |
| | [scope_contract.md](01_product/scope_contract.md) | MVP user story-k, elfogadási kritériumok, a tesztekhez kötve, DoD |
| | [capability_map.md](01_product/capability_map.md) | képességek (Value / Productization) bizonyítékkal és teszttel |
| | [metrics.md](01_product/metrics.md) | North Star és guardrail metrikák, mérési terv |
| 02 Architektúra | [c4_context_container.md](02_architecture/c4_context_container.md) | C4 Context, Container és telepítési nézet |
| | [c4_component.md](02_architecture/c4_component.md) | a backend komponensei és felelősségei |
| | [quality_attributes.md](02_architecture/quality_attributes.md) | minőségi jellemzők, mérhető szcenáriók |
| | [adr/](02_architecture/adr/) | 11 architektúra-döntés (ADR-0001 … ADR-0011) |
| | [tech_debt.md](02_architecture/tech_debt.md) | tudatos kompromisszumok és ütemterv |
| 03 Tervezés | [api.md](03_design/api.md) | REST API v1: hitelesítés, jogosultsági mátrix, végpontok, példák |
| | [data_model.md](03_design/data_model.md) | entitások, kapcsolatok, invariánsok, migráció, adatélettartam |
| | [error_handling.md](03_design/error_handling.md) | hibamodell, hibakódok, felhasználói üzenetek, retry |
| 04 Minőség | [test_strategy.md](04_quality/test_strategy.md) | tesztpiramis, melyik szint mit tesztel, quality gate-ek |
| | [test_report.md](04_quality/test_report.md) | tesztkészletek, utolsó futások, lefedettség, hiányok |
| | [performance.md](04_quality/performance.md) | terheléses mérés módszere és eredménye |
| 05 Biztonság és üzemeltetés | [threat_model.md](05_security_ops/threat_model.md) | STRIDE fenyegetések, mitigációk a kódban, maradó kockázat |
| | [privacy_licensing.md](05_security_ops/privacy_licensing.md) | adatkezelés, megőrzés, hozzáférés, licencek |
| | [deploy_runbook.md](05_security_ops/deploy_runbook.md) | környezetek, telepítés, rollback, mentés, incidensek |
| | [observability.md](05_security_ops/observability.md) | naplózás, health, metrikák, hibakeresés |
| 06 Kiadás | [demo_script.md](06_release/demo_script.md) | 10 perces, lépésről lépésre bemutató |
| | [scorecard.md](06_release/scorecard.md) | önértékelés a 100 pontos scorecard szerint |
| | [../CHANGELOG.md](../CHANGELOG.md) | verziók és változások |
| 07 AI | [ai_manifest.md](07_ai/ai_manifest.md) | eszközök, felhasználási területek, tiltások, döntések |
| | [prompt_log.md](07_ai/prompt_log.md) | a meghatározó promptok és eredményük |
| | [verification_log.md](07_ai/verification_log.md) | az AI-javaslatok ellenőrzése és eredménye |
| UX | [ux/README.md](ux/README.md) | pageflow, képernyőleltár (`screens.csv`), képernyőképek, user journey-k, design rendszer, önértékelés |

## Háttéranyagok (kutatás)

| Anyag | Tartalom |
|---|---|
| [interviews/](interviews/) | 5 anonimizált felhasználói interjú (a personák forrása) |
| [market/competitors.csv](market/competitors.csv) | versenytárs-összevetés |
| [prd.yaml](prd.yaml) | a kezdeti termékkövetelmény-dokumentum (v0.2, történeti) |
| [spec/](spec/) | a v0.2-es termékspecifikáció és user story-k (történeti; a hatályos: [scope_contract.md](01_product/scope_contract.md)) |
| [../wireframes/](../wireframes/README.md) | a fejlesztés elején készült vázlatok; az eltérések: [ux/README.md](ux/README.md#kapcsolat-a-korábbi-tervekkel) |
| [process/dor_dod.md](process/dor_dod.md) | Definition of Ready / Done munkaszabályok |
| [ai/ai_log.jsonl](ai/ai_log.jsonl) | az AI-használat nyers naplója (a prompt log forrása) |
| [ai/usage_plan.yaml](ai/usage_plan.yaml) | az AI-használat 2026. májusi terve |
