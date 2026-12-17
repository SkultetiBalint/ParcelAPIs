# ADR-0004 – Telepítés: Docker compose egy VM-en, Caddy reverse proxyval

| Mező | Érték |
|---|---|
| Dátum | 2026-05-03 (módosítva: 2026-11-13) |
| Státusz | Elfogadva |
| Döntéshozó | Skultéti Bálint |

## Kontextus

Kis költség (havi néhány euró), EU-s adatközpont, 15 percen belüli indíthatóság, saját
infrastruktúrán is futtatható megoldás kell. Az első terv a frontendet külön statikus hostingon
(Vercel/Netlify) futtatta volna, ami külön domaint, CORS-t és két telepítési folyamatot jelentett
volna; a compose-fájl nem volt teljes, és beégetett jelszót tartalmazott.

## Döntés

Négy konténer egy `compose.yaml`-ban (`db`, `parcel-api`, `gateway`, `web`), helyben és élesben is.
A `web` konténer (Caddy) szolgálja ki a felületet és továbbítja a `/gateway-api/*` kéréseket, így a
böngésző szemszögéből **egyetlen origin** van (nincs CORS). Élesben a `compose.prod.yaml` kiegészítés:
csak a 80/443 port publikus, a Caddy automatikus HTTPS-t kér, nincs demó adat. Minden titok `.env`-ből jön.

## Alternatívák

1. **Statikus frontend külön hostingon + API VM-en** – CDN-előny, de két telepítés, CORS, két domain.
2. **Kubernetes (k3s)** – skálázható, de egy VM-hez aránytalan üzemeltetési teher.
3. **PaaS (Render, Railway)** – kényelmes, de vendor lock-in és EU-s adattárolás nem mindig garantált.

## Következmények

- \+ Egy parancs helyben és élesben; a CI ugyanazt a compose-t futtatja, mint az éles környezet.
- \+ Egyetlen origin: egyszerűbb CSP, nincs CORS-konfiguráció.
- − Egy VM = egyetlen hibapont; a rendelkezésre állást a restart policy és a napi mentés támogatja, nem redundancia.

## Ellenőrzés

`system-ci.yml`: `docker compose up --build --wait` + `scripts/smoke.sh` (15 ellenőrzés) minden pushnál.
Éles telepítés nem történt; az éles indítás és füstteszt lépései: [deploy_runbook.md](../../05_security_ops/deploy_runbook.md).
