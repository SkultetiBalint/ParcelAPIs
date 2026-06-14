# Smoke teszt szkriptek

A `deploy/target.yaml` smoke specifikáció megvalósításai különböző futtatókhoz:

| Fájl | Mire való |
|---|---|
| `smoke.yaml` | Deklaratív YAML smoke spec — bármilyen YAML-alapú HTTP runner futtathatja |
| `smoke.http` | VS Code REST Client / IntelliJ HTTP Client formátum — interaktív futtatás |
| `smoke.sh` | Egyszerű bash + curl változat — CI-ben és lokálisan is fut |

## Futtatás lokálisan

```bash
# A backend és gateway fusson (lásd deploy/target.yaml `serve` blokk)
chmod +x scripts/smoke.sh
./scripts/smoke.sh
```

Várt kimenet (5/5 sikeres):

```
── ParcelAPI smoke teszt ──
Backend:  http://localhost:8081
Gateway:  http://localhost:8082

  ✓ Backend /actuator/health (HTTP 200)
  ✓ Backend /v3/api-docs (HTTP 200)
  ✓ Gateway login sikeres (token kinyerve)
  ✓ Hitelesített dashboard endpoint (HTTP 200)
  ✓ Validációs hiba (400 várt) (HTTP 400)

Eredmény: 5 sikeres, 0 sikertelen
```

## Futtatás CI-ben

A GitHub Actions workflow (`.github/workflows/ci.yml`) az alábbiakat csinálja:
1. Felépíti a Docker compose-t (`docker compose -f docker-compose.prod.yaml up -d`)
2. Vár 45 mp-et (lásd `target.yaml` `startup_grace_seconds`)
3. Futtatja `./scripts/smoke.sh http://localhost:8081 http://localhost:8082`
4. Ha bármi failel, a CI piros lesz

## Mérés (NFR-2)

A `docs/spec/product_spec_v0.2.md` előírja, hogy a smoke pass arány **≥ 95%** legyen
a CI utolsó 10 futása alatt. Ez a GitHub Actions UI-jából kiolvasható, vagy
egy egyszerű SQL-szerű `gh run list --workflow=ci.yml --limit 10` paranccsal.
