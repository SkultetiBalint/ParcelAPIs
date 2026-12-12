# Prompt log

A P-01–P-10 bejegyzések forrása a nyers napló ([ai_log.jsonl](../ai/ai_log.jsonl)); a promptok szövege
ott nincs rögzítve, ezért a cél alapján rövidítve szerepelnek. A P-11-től a promptok szó szerint
vagy rövidítve, a 2026. novemberi munkamenetből származnak.

| ID | Dátum | Cél | Prompt (rövidítve) | Az AI javaslata | Hová került | Kézi módosítás |
|---|---|---|---|---|---|---|
| P-01 | 2026-04-27 | színpaletta | „Tervezz brand kék + narancs palettát a csomagkezelőhöz” | Tailwind színskálák | `ParcelFrontend/tailwind.config.js` | hiányzó 200-as árnyalatok kézzel |
| P-02 | 2026-04-29 | 500-as hiba oka | napló + „miért 500 az értesítéseknél?” | enum-eltérés a `data.sql`-lel | `NotificationTypeEnum` | a hibát a hallgató reprodukálta |
| P-03 | 2026-05-01 | kerület-választó | „Budapestnél kerület alapján töltse ki az irányítószámot” | 23 kerületes lista | `apms-page.component.ts` | irányítószámok kézi ellenőrzése |
| P-04 | 2026-05-03 | PATCH hiba a gatewayben | napló + „Invalid HTTP method: PATCH” | Feign + OkHttp | gateway `pom.xml` (2026-11-ben kiváltva, ADR-0001) | – |
| P-05 | 2026-05-03 | lejárt csomagok | „a lejárt határidejű csomagok READY-ben maradnak” | lejárat olvasáskor | `ParcelService` (2026-11-ben ütemezett lejáratra cserélve, ADR-0008) | böngészős kézi teszt |
| P-06 | 2026-05-03 | automata inaktiválása | „csak üres automata legyen inaktiválható” | service-szintű ellenőrzés | `ApmService` | a szabályt a hallgató adta |
| P-07 | 2026-05-04 | PRD váz | „YAML séma problémához, personához, scope-hoz” | PRD sablon | `docs/prd.yaml` | a tartalom az interjúkból |
| P-08 | 2026-05-04 | füstteszt | „smoke teszt 3 formátumban” | yaml, .http, bash | `scripts/` (2026-11-ben a teljes láncra átírva) | a végpontok kiválasztása |
| P-09 | 2026-05-04 | Terraform refaktor | „szedd külön a providert” | `providers.tf` | `infra/terraform` | átolvasás |
| P-10 | 2026-05-04 | nyomonkövethetőség | „story → AC → teszt → kód tábla” | táblázatsablon | `docs/traceability.md` (2026-11-ben a scope_contract váltotta) | a mapping ellenőrzése |
| P-11 | 2026-11-13 | átvilágítás | „Olvasd el az Emailek.docx-et (kritika), az Üzenetek.docx-et (konzulensi útmutatás), a két PDF-et (minta és követelmények), majd nézd át a programot és a dolgozatot; vesd össze az elvárásokkal külön a programot és a dokumentációt … Teljesen meg kell felelni nekik.” | pontos hiánylista programra és dolgozatra | Claude Docs átvilágító dokumentum (a repón kívül) | – |
| P-12 | 2026-11-13 | a program átdolgozása | „Módosítsd a kritikák, dokumentációk és az elvárások alapján a programot úgy, hogy megfeleljen mindennek.” | terv: biztonság, adatmodell, API v1, gateway, frontend, tesztek, CI, infra, docs | a teljes repó (CHANGELOG 1.0.0) | lásd P-13 |
| P-13 | 2026-11-13 | keretek tisztázása | kérdés–válasz: frissítés („Mindkettőt”), kézbesítés („Közvetlenül a mappába”), dokumentumok („a kóddal együtt”), Maven elérhetetlensége („helyben futtatom”) | a választásoknak megfelelő megvalósítás | – | a hallgató döntései (ai_manifest) |
| P-14 | 2026-11-13 – 11-14 | a backend ellenőrzése a saját gépen | a `mvnw verify` kimenetei, majd: „Nézd át őket, majd ellenőrizd le a dockerkapcsolatot is” | diagnózis a naplókból: (1) a Maven Java 8-cal futott → JDK 17; (2) nem futott a Docker; (3) a Docker Engine 29 elutasítja a Testcontainers alapértelmezett 1.32-es API-verzióját → `api.version=1.44` | `ParcelAPI/pom.xml` (failsafe), README hibaelhárítás | a hallgató futtatta a parancsokat és indította a Dockert; eredmény: 114 + 65 teszt zöld (V-15) |
| P-15 | 2026-11-13 | Docker-kapcsolat helyreállítása | a Docker Desktop Gordon asszisztensével (a prompt szövege nincs rögzítve) | `.env` létrehozása; a két Dockerfile-ba a `mvnw` Windowsos sorvégeinek eltávolítása a konténerben | `ParcelAPI/Dockerfile`, `ParcelAPIGateway/Dockerfile` | a módosítást a Claude átnézte és megtartotta, egy elavult megjegyzést javított mellette |
| P-16 | 2026-12-08 | a dolgozat átírása, scorecard, ágkezelés | „Ez jó hogyha megcsinálnád amiket nélkülem is meg tudsz. Nagyon alaposan a követelményeknek megfelelve. Az MI fejezetet egyenlőre még hagyd ki, a végén egy alapos ellenőrzést csinálj, ahol kijavítod a logikai hibákat, értelmetlen/nem összefüggő mondatokat, rossz hivatkozásokat …” | a dolgozat új változata a minta szerkezetében, a kódhoz igazítva (a kódrészletek szkripttel, szó szerint a repóból), új ábrák; scorecard-tervezet; ágkezelési és kiadási szabály; a talált dokumentáció–kód eltérések javítása | `dokumentacio/ParcelAPI_szakdolgozat_v2.docx`, `docs/06_release/scorecard.md`, `docs/process/dor_dod.md`, `README.md`, `compose.yaml`, `ParcelFrontend/angular.json`, további docs-fájlok (V-18–V-22) | [IDE KELL ADAT: a hallgató átnézése és döntései] |
