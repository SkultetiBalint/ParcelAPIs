# Prompt log


| ID | Dátum | Cél | Prompt (rövidítve) | Az AI javaslata | Hová került | Kézi módosítás |
|---|---|---|---|---|---|---|
| P-01 | 2026-04-27 | színpaletta | „Tervezz brand kék + narancs palettát a csomagkezelőhöz” | Tailwind színskálák | `ParcelFrontend/tailwind.config.js` | hiányzó 200-as árnyalatok kézzel |
| P-02 | 2026-05-01 | kerület-választó | „Budapestnél kerület alapján töltse ki az irányítószámot” | 23 kerületes lista | `apms-page.component.ts` | irányítószámok kézi ellenőrzése |
| P-03 | 2026-05-03 | lejárt csomagok | „a lejárt határidejű csomagok READY-ben maradnak” | lejárat olvasáskor | `ParcelService` (2026-11-ben ütemezett lejáratra cserélve, ADR-0008) | böngészős kézi teszt |
| P-04 | 2026-05-03 | automata inaktiválása | „csak üres automata legyen inaktiválható” | service-szintű ellenőrzés | `ApmService` | a szabályt a hallgató adta |
| P-05 | 2026-05-04 | PRD váz | „YAML séma problémához, personához, scope-hoz” | PRD sablon | `docs/prd.yaml` | a tartalom az interjúkból |
| P-06 | 2026-05-04 | füstteszt | „smoke teszt 3 formátumban” | yaml, .http, bash | `scripts/` (2026-11-ben a teljes láncra átírva) | a végpontok kiválasztása |
| P-07 | 2026-05-04 | Terraform refaktor | „szedd külön a providert” | `providers.tf` | `infra/terraform` | átolvasás |
| P-08 | 2026-05-04 | nyomonkövethetőség | „story → AC → teszt → kód tábla” | táblázatsablon | `docs/traceability.md` (2026-11-ben a scope_contract váltotta) | a mapping ellenőrzése |
| P-09 | 2026-05-12 | CI-hibák és Trivy-találatok az első feltöltés után | „CI-től ezeket a visszajelzéseket kaptam: … Találd meg, és mondd el a hibák forrását, hogy kijavíthassam?”| diagnózis: a commitból kimaradtak a törlések; Maven Central 429; nem létező Trivy-verzió; hiányzó futtathatósági jogok; a Trivy-találatok javítása (Spring Boot 3.5.16, pgjdbc 42.7.15, nem root webkonténer) | `.github/workflows/system-ci.yml`, `.github/workflows/backend-ci.yml`, `.github/dependabot.yml`, `ParcelAPI/pom.xml`, `ParcelAPIGateway/pom.xml`, `ParcelFrontend/Dockerfile` | a hallgató kijavította a hibákat, pusholta és beolvasztotta (PR #22, #30); a `main` minden futása zöld|
| P-10 | 2026-05-22 | terheléses mérés | Végezz el terheléses mérést CI-ban | a mérés a CI-ban fut (k6, ellenőrzőösszeggel telepítve), az összesítő annotációként is olvasható | `.github/workflows/perf-ci.yml`, `scripts/load-test.js`, `docs/04_quality/performance.md` (V-25) | a hallgató pusholta (PR #31) és átnézte |