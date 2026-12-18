# Szkriptek

| Fájl | Mire való |
|---|---|
| `smoke.sh` | Füstteszt a teljes, futó rendszeren (web → gateway → backend → adatbázis). CI-ben és élesítés után is fut. |
| `smoke.yaml` | Ugyanezek a lépések deklaratív formában (dokumentáció, más futtatókhoz). |
| `smoke.http` | Kézi API-próbák VS Code REST Client / IntelliJ HTTP Client eszközzel. |
| `backup-db.sh` | Tömörített adatbázis-mentés a futó `db` konténerből, megőrzési idővel (élesben napi cron). |
| `restore-db.sh` | Visszaállítás egy `backup-db.sh` mentésből: leállítja az alkalmazást, visszatölti az adatbázist, majd újraindít (CI: `restore-ci.yml`). |
| `load-test.js` | Terheléses mérés k6-tal: 50 virtuális felhasználó, 3 perc (CI: `perf-ci.yml`; eredmény: `docs/04_quality/performance.md`). |

## Füstteszt

```bash
cp .env.example .env            # töltsd ki (demó profil)
docker compose up -d --build --wait
./scripts/smoke.sh http://localhost:8080
```

Várt kimenet (részlet):

```
── ParcelAPI füstteszt: http://localhost:8080 ──
  ✓ Felület (index.html) (HTTP 200)
  ✓ Publikus statisztika (HTTP 200)
  ✓ Token nélkül védett végpont (HTTP 401)
  ...
Eredmény: 15 sikeres, 0 hibás
```

Élesben (demó fiókok nélkül) a bejelentkezési adatokat környezeti változóban kell
megadni: `SMOKE_ADMIN_USER`, `SMOKE_ADMIN_PASSWORD`, `SMOKE_CLIENT_USER`, `SMOKE_CLIENT_PASSWORD`.

## Mentés

```bash
./scripts/backup-db.sh /opt/parcelapi/backups 14
```

Visszaállítás és a mentések ellenőrzése: `docs/05_security_ops/deploy_runbook.md`.
