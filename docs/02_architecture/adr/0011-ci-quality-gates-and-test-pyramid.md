# ADR-0011 – CI minőségkapuk és háromszintű tesztpiramis

| Mező | Érték |
|---|---|
| Dátum | 2026-11-13 |
| Státusz | Elfogadva |
| Döntéshozó | Skultéti Bálint |

## Kontextus

A korábbi CI csak a backend unit tesztjeit futtatta, a gateway és a frontend tesztjei nem futottak,
a füstteszt fél rendszert indított, és a repóban kézzel írt (nem valós futásból származó) tesztjelentés volt.

## Döntés

- **Tesztpiramis:** sok gyors egységteszt (üzleti szabályok, Mockito / Vitest), integrációs tesztek
  valódi PostgreSQL-lel (Testcontainers, a teljes Spring kontextussal és szűrőlánccal), kevés E2E
  böngészőteszt (Playwright, álszerverrel) és egy füstteszt a teljes, konténeres rendszeren.
- **Minőségkapuk (bármelyik bukása leállítja a futást):** Checkstyle és ESLint; egység- és integrációs
  tesztek; lefedettségi küszöb (backend 70%, gateway 80%, frontend 70% sor); frontend build
  költségvetés; compose + füstteszt; Trivy (kritikus/magas, javítható sérülékenység, rossz
  konfiguráció, titok a repóban); Terraform `fmt`/`validate`.
- Jelentések csak CI-artifactként; a repóban nincs generált jelentés.
- Dependabot hetente frissítési PR-t nyit.

## Alternatívák

1. **Csak unit tesztek** – gyors, de a jogosultság, a migráció és az adatbázis-szabályok hibái nem derülnek ki.
2. **H2 memóriaadatbázis az integrációs tesztekhez** – gyorsabb, de eltér a PostgreSQL-től (CHECK, partial index, SQL-függvények).
3. **Sok E2E teszt a valódi backenddel** – a legvalósághűbb, de lassú és törékeny; ezt a füstteszt fedi le vékonyan.

## Következmények

- \+ Minden MVP elfogadási kritériumhoz automata teszt tartozik ([scope_contract.md](../../01_product/scope_contract.md)).
- − A backend integrációs tesztjeihez Docker kell (helyben is); alternatíva: `TEST_DB_URL` meglévő adatbázisra.
- − A CI-futás néhány perc: 2026-12-12-én a backend 2,0, a felület 1,7, a rendszerteszt és a Trivy 2,5 perc
  volt (párhuzamosan futnak). A terheléses mérés 5,3 perc, ezért nem minden változtatásnál fut (`perf-ci.yml`).

## Ellenőrzés

A workflow-k: `.github/workflows/backend-ci.yml`, `frontend-ci.yml`, `system-ci.yml`, `terraform.yml`,
`perf-ci.yml`, `restore-ci.yml`. Zöld futások a `main` ágon (2026-12-12): [backend](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48970795610), [felület](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48970795601),
[rendszer + Trivy](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48970795625); terheléses mérés: [perf-ci](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48981045236). Részletek: [test_report.md](../../04_quality/test_report.md).
