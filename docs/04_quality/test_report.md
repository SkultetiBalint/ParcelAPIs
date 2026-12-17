# Tesztjelentés

Ez a jelentés a legutóbbi **ténylegesen lefuttatott** eredményeket rögzíti: a fejlesztői gépen mért
futásokat a dátummal és a környezettel, a CI-futásokat a futás hivatkozásával.

## Összefoglaló

| Készlet | Parancs | Tesztek | Utolsó futás | Eredmény | Lefedettség |
|---|---|---|---|---|---|
| Frontend unit + komponens | `npm run test:coverage` | 101 | 2026-11-13 (fejlesztői környezet, Node 22, Vitest 5.1) | ✅ 101/101 | sor 85,1% · utasítás 82,4% · ág 74,4% · függvény 75,2% (küszöb: 70%) |
| Frontend E2E | `npm run e2e` | 14 (4 flow + 10 axe-vizsgálat: minden oldal és a kiszállítás ablak) | 2026-11-13 (Chromium, Playwright 1.63) | ✅ 14/14 | – |
| Frontend lint | `npm run lint` | – | 2026-11-13 | ✅ „All files pass linting” | – |
| Frontend éles build | `npm run build` | – | 2026-12-08 | ✅ kezdő csomag 360,05 kB (költségvetés: 450 kB felett figyelmeztetés, 500 kB felett hiba) | – |
| Backend unit | `cd ParcelAPI && ./mvnw test` | 114 eset (97 metódus) | 2026-11-13 (a hallgató gépe: Windows, JDK 17.0.16, Maven 3.9.9) | ✅ 114/114, Checkstyle hibátlan | a JaCoCo-összesítés az integrációs tesztekkel együtt készül |
| Backend integráció + contract | `./mvnw verify` | 65 eset (39 metódus) | 2026-11-14 (a hallgató gépe: Windows, JDK 17.0.16, Docker Desktop, Engine 29.9.3) | ✅ 65/65 | JaCoCo (unit+IT): utasítás 90,9% · sor 92,7% · ág 74,1% (küszöb 70%, teljesül) |
| Gateway | `cd ParcelAPIGateway && ./mvnw verify` | 14 | 2026-11-13 (a hallgató gépe: Windows, JDK 17.0.16) | ✅ 14/14, Checkstyle hibátlan | utasítás 93,0% · sor 94,7% · ág 77,3% (küszöb 80%, teljesül) |
| Rendszer (füst) | `./scripts/smoke.sh http://localhost:8080` | 15 ellenőrzés | 2026-12-14 (CI, `system-ci`, `main` @ `ed280f1`, négy konténer Docker Compose-zal) | ✅ 15/15 (a szkript csak hibátlan futásnál lép ki 0-val) | – |
| Terheléses mérés | k6 2.4.0 (`perf-ci.yml`), 50 virtuális felhasználó, 3 perc | 29 573 kérés | 2026-12-12 (CI) | ✅ a küszöbök teljesültek: a csomaglista p95-e 11,9 ms (cél: < 300 ms), hibaarány 0% ([performance.md](performance.md)) | – |
| Mentés–visszaállítás | `restore-ci.yml`: mentés, minden tábla kiürítése, `scripts/restore-db.sh`, sorszám-összevetés, füstteszt | 8 tábla (254 sor) + 15 füstteszt-ellenőrzés | 2026-12-14 (CI, [futás](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49252265119)) | ✅ minden tábla sorszáma egyezik; visszaállítás 33,5 s; füstteszt 15/15 ([deploy_runbook](../05_security_ops/deploy_runbook.md#mentés-és-visszaállítás)) | – |
| Biztonsági vizsgálat | Trivy 0.70.0 (`system-ci.yml`) | függőségek, konfiguráció, titkok | 2026-12-14 (CI, `main` @ `ed280f1`) | ✅ 0 magas/kritikus találat; az első futás 6 függőség- és 1 Dockerfile-találatát javítottam ([V-18](../07_ai/verification_log.md)) | – |

CI-futások a `main` ágon (`ed280f1`, 2026-12-14), mind zöld: [Backend CI](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526340),
[Frontend CI](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526460), [Rendszerteszt + Trivy](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49253526342). Jelentések: a futások artifactjai
(`parcel-api-test-reports`, `gateway-test-reports`, `frontend-reports`); a GitHub 14 napig őrzi őket.

Frontend futás kimenete (2026-11-13):

```
 Test Files  15 passed (15)
      Tests  101 passed (101)
All files          |   82.41 |    74.36 |   75.22 |   85.06 |
Statements   : 82.41% ( 2231/2707 )
Branches     : 74.36% ( 560/753 )
Functions    : 75.22% ( 249/331 )
Lines        : 85.06% ( 1447/1701 )

Running 14 tests using 4 workers
  14 passed (50.1s)
```

Backend futás kimenete (`ParcelAPI`, `mvnw.cmd verify`, 2026-11-14):

```
[INFO] Tests run: 114, Failures: 0, Errors: 0, Skipped: 0          (unit, surefire)
Found Docker environment with local Npipe socket (npipe:////./pipe/docker_engine)
  Server Version: 29.9.3   API Version: 1.56
[INFO] Tests run: 65, Failures: 0, Errors: 0, Skipped: 0           (integráció + contract, failsafe)
[INFO] All coverage checks have been met.
[INFO] BUILD SUCCESS   (Total time: 29.577 s)
```

Gateway (`ParcelAPIGateway`, `mvnw.cmd verify`, 2026-11-13): `Tests run: 14, Failures: 0`, `All coverage checks have been met.`, `BUILD SUCCESS`.

## Mit fednek le a tesztek (kockázat szerint)

| Kockázat | Tesztek |
|---|---|
| Jogosulatlan hozzáférés, idegen adat | `SecurityIT`, `ParcelScopingIT`, `AuthIT`, `JwtServiceTest`, `http.interceptors.spec.ts`, `auth.guards.spec.ts` |
| Túlfoglalt automata, szabálytalan állapot | `CapacityIT`, `ParcelStatusEnumTest`, `ParcelServiceTest`, `FlywayMigrationIT` |
| Lejárat és rekesz-felszabadítás | `ParcelExpiryServiceTest`, `ParcelExpiryIT` |
| Belső részlet kiszivárgása hibában | `GlobalExceptionHandlerTest`, `GatewayBackendDownTest`, `ContractIT` |
| API-szerződés eltérése | `ContractIT`, `api.service.spec.ts` |
| Felületi regresszió, akadálymentesség | komponens-specek, `e2e/app.spec.ts` |

## Talált és javított hibák (regressziós tesztekkel)

| Hiba | Hogyan derült ki | Regressziós teszt |
|---|---|---|
| Kisbetűvel beírt automata-/csomagkód elbukott a kliensoldali validáción (a mező csak megjelenítésben volt nagybetűs) | `other-pages.spec.ts` (automata létrehozása) | ugyanaz a teszt |
| Elégtelen kontraszt (fehér szöveg a `brand-600` és `accent-500` gombokon, 4,29:1 és ~2,8:1) | axe-core az E2E-ben | `e2e/app.spec.ts` akadálymentességi teszt |
| A CSP blokkolta volna az Angular build által beszúrt inline szkriptet (kritikus CSS) | a build kimenetének átnézése | build-beállítás (`inlineCritical: false`); E2E |
| Jogosulatlan kérés 400-at kapott 403 helyett, mert a validáció a `@PreAuthorize` előtt futott | `SecurityIT` tervezése közben | `SecurityIT` (URL-szintű szabályok) |

Részletek: [verification_log.md](../07_ai/verification_log.md).

## Ismert hiányosságok

- A táblázat tesztszámai és lefedettségi értékei a fejlesztő gépén mért futásokból valók; a CI ugyanezeket
  a készleteket futtatta zölden (fenti linkek); a részletes jelentések a futások oldalán, artifactként
  tölthetők le (14 napig).
- Az E2E tesztek API-álszerverrel futnak; a valódi láncot csak a füstteszt ellenőrzi, felületi
  lépések nélkül.
- Az akadálymentességi (axe) vizsgálat minden oldalt és a kiszállítás ablakát lefedi, de csak automatikusan;
  valódi képernyőolvasós próba még nem történt ([ux/journeys.md](../ux/journeys.md#akadálymentesség-minimum)).
- Terheléses mérés még nincs ([performance.md](performance.md)).
- Párhuzamos foglalás (optimista zár) nincs külön, valódi párhuzamosságú integrációs tesztben; a
  hibaleképezést (409/2006) a `GlobalExceptionHandlerTest` ellenőrzi.

## Flaky tesztek

Jelenleg nincs ismert flaky teszt. Kezelés: [test_strategy.md](test_strategy.md#flaky-tesztek-kezelése).
