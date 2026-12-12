# Jelentések

A teszt- és lefedettségi jelentések **nem** kerülnek verziókezelésbe: minden CI-futás
előállítja és artifactként csatolja őket (GitHub → Actions → az adott futás → Artifacts).

| Jelentés | Hol keletkezik | Artifact neve |
|---|---|---|
| Backend egység- és integrációs tesztek (JUnit XML) | `ParcelAPI/target/surefire-reports`, `failsafe-reports` | `parcel-api-test-reports` |
| Backend lefedettség (JaCoCo, küszöb 70%) | `ParcelAPI/target/site/jacoco` | `parcel-api-test-reports` |
| Gateway tesztek és lefedettség (küszöb 80%) | `ParcelAPIGateway/target/...` | `gateway-test-reports` |
| Frontend lefedettség (Vitest, küszöb 70%), E2E (Playwright) | `ParcelFrontend/coverage`, `playwright-report` | `frontend-reports` |
| Lint (Checkstyle, ESLint) | a build része; hiba esetén a futás elbukik | – |
| Sérülékenység-vizsgálat (Trivy) | `system-ci.yml` | a futás naplója |

Helyben ugyanezek: `./mvnw verify` (ParcelAPI, ParcelAPIGateway) és
`npm run test:coverage && npm run e2e` (ParcelFrontend).

A szakdolgozat mellékletébe kerülő számokat (tesztszám, lefedettség) egy konkrét,
megnevezett CI-futás artifactjaiból kell átvenni – lásd `docs/06_release/scorecard.md`.
