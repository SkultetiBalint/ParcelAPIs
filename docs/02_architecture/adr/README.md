# Architektúra-döntések (ADR)

Sablon: cím, dátum, státusz, kontextus, döntés, alternatívák, következmények, ellenőrzés (verification).

| ADR | Döntés | Státusz |
|---|---|---|
| [0001](0001-microservice-gateway-pattern.md) | Különálló, vékony API-gateway a backend előtt | Elfogadva (módosítva: általános továbbító) |
| [0002](0002-jwt-stateless-authentication.md) | Állapotmentes JWT, adatbázisban tárolt fiókokkal | Elfogadva (módosítva) |
| [0003](0003-tailwind-and-standalone-angular.md) | Angular standalone + signalok, zoneless, Tailwind | Elfogadva (módosítva) |
| [0004](0004-deployment-target.md) | Docker compose egy VM-en, Caddy reverse proxy | Elfogadva (módosítva) |
| [0005](0005-iac-terraform-strategy.md) | Terraform + cloud-init a Hetznerhez | Elfogadva (módosítva) |
| [0006](0006-postgresql-flyway-migrations.md) | PostgreSQL + Flyway migrációk, `ddl-auto=validate` | Elfogadva |
| [0007](0007-rest-api-versioning-and-error-model.md) | REST `/api/v1`, egységes hibaobjektum saját kódokkal | Elfogadva |
| [0008](0008-parcel-state-machine-and-expiry.md) | Explicit állapotgép, ütemezett és kérésidejű lejárat | Elfogadva |
| [0009](0009-structured-logging-and-request-id.md) | JSON napló, kérés-azonosító, Actuator + Prometheus | Elfogadva |
| [0010](0010-user-accounts-separate-from-clients.md) | Bejelentkezési fiókok külön táblában az ügyfelektől | Elfogadva |
| [0011](0011-ci-quality-gates-and-test-pyramid.md) | CI minőségkapuk és háromszintű tesztpiramis | Elfogadva |
