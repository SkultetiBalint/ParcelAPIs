# ADR-0004 — Deployment cél választása

| Mező | Érték |
|---|---|
| Státusz | Elfogadva |
| Dátum | 2026-05-03 |
| Döntéshozó | Skulteti Bálint |

## Kontextus

A ParcelAPI projekt 3 részből áll:
- `ParcelAPI` — Spring Boot backend, PostgreSQL adatbázissal
- `ParcelAPIGateway` — Spring Boot gateway
- `ParcelFrontend` — Angular 19 statikus build

A v0.2 verzió még nem üzemszerű telepítésre kerül, de szakdolgozati értékelés
és későbbi pilóta deploy szempontjából el kell dönteni a cél platformot.

Az igények és kényszerek:

- **Költség**: szakdolgozati keret, lehetőleg ingyenes vagy minimális (havi < 5000 Ft)
- **Egyszerűség**: egy demonstráció előtt 5-10 percen belül induljon
- **On-prem barát**: a projekt cél piaca (kis logisztika, IT vezetők) saját
  infrastruktúrán szeretné futtatni — vendor-lock kerülendő
- **Magyar jelenlét**: ha lehet, EU/HU adatközpont (GDPR megfelelőség)
- **Preview / staging környezet**: a védés előtt élő, kapcsolható verzió

## Döntés

**Hibrid megközelítés — Docker compose VM + statikus frontend hosting:**

1. **Backend + Gateway + PostgreSQL** → Docker compose egy DigitalOcean / Hetzner / ELTE-VM-en
   - Egyetlen `docker-compose.yaml` indítja mind a 3 service-t (backend, gateway, db)
   - HTTPS Caddy / Nginx reverse proxy-val (Let's Encrypt automatikus tanúsítvány)
   - Hetzner CPX11 (~5 EUR / hó) vagy ELTE-s VM (díjmentes)

2. **Frontend** → statikus build, Vercel vagy Netlify
   - Az Angular `dist/` mappa egyszerűen feltölthető
   - Free tier elegendő (kis forgalom)
   - Globális CDN-ből gyors válaszidő

A két komponens HTTPS-en keresztül kommunikál; CORS a gateway-en engedélyezve a frontend domainre.

## Indoklás

### Előnyök

- **Költséghatékonyság**: a frontend ingyen, a backend ~5 EUR/hó. Szakdolgozati
  keret bőven elég.
- **Container portabilitás**: a Docker compose később bárhová költöztethető
  (AWS ECS, Azure Container Apps, Kubernetes), nincs vendor-lock.
- **Frontend-skálázás külön**: a statikus build CDN-ből szolgál ki, így a
  backend forgalom nem dobja le a frontendet.
- **HTTPS out-of-the-box**: a Vercel automatikusan biztosít, a Caddy
  proxynál Let's Encrypt 1 perces setup.
- **Gyors preview deploy**: a frontend git push-ra automatikusan deploy-ol.
- **Magyar / EU adatközpont**: a Hetzner Falkenstein (DE) vagy a Vercel EU
  régió GDPR-konform.

### Hátrányok

- **Két helyen kell konfigurálni**: a backend és a frontend külön deploy.
  Mitigáció: deploy script (`Makefile` / `scripts/deploy.sh`) automatizálja.
- **CORS konfig**: a frontend és a backend domainje eltérő. Mitigáció: a
  gateway `CorsConfig` központosítja.
- **Kézi VM karbantartás**: OS frissítés, backup. Mitigáció: rövid életű
  szakdolgozati demo, nem produkciós workload.

## Alternatívák

### A) Minden a Vercel / Netlify-on (statikus + serverless API)

**Előny**: egyetlen platform, automatikus deploy.
**Hátrány**: Spring Boot **nem fut** serverless függvényként a Vercelen
(JVM cold start túl hosszú). A teljes backend újraírása szükséges Node.js-re
vagy serverless Java-ra, ami irreális szakdolgozati keretben.
**Miért nem ezt választottuk**: stack-átírást igényelne.

### B) Heroku-szerű PaaS (Railway, Render, Fly.io)

**Előny**: Spring Boot támogatott, automatikus deploy git-ből, integrált DB.
**Hátrány**: free tier-ek szűkebbek (Railway havi 5 USD limit, Render free tier
500 perc/hó cold-start), vendor-lock erősebb (saját környezeti változók,
CLI-k), és a 3 service együtt drágább lehet mint egy VM.
**Miért nem ezt választottuk**: a 3 service együtt $15-20/hó-ra jön ki, ami
drágább mint a VM-megoldás.

### C) Kubernetes (GKE / AKS / k3s)

**Előny**: ipari standard, skálázható, deklaratív.
**Hátrány**: szakdolgozati projekthez agyontervezés. K8s setup fél napot vesz
igénybe (manifest írás, Helm chart, ingress controller). Free tier nincs.
**Miért nem ezt választottuk**: a komplexitás aránytalan a tényleges
forgalomhoz.

### D) Saját laptop / tunnel (ngrok, cloudflared)

**Előny**: ingyenes, gyors.
**Hátrány**: a védés napján a laptopnak online kell lennie. Megbízhatatlan.
**Miért nem ezt választottuk**: nem produkciós használatra.

## Következmények

- A repo gyökerébe kerül egy `docker-compose.prod.yaml` (a fejlesztői
  `compose.yaml` mellett), ami HTTPS-en kiteszi a 8082-es portot.
- A `ParcelFrontend/src/environments/environment.prod.ts` a Vercel domain-jét
  használja API base URL-ként.
- A Vercel project a `ParcelFrontend/` mappára mutat, build command:
  `npm ci && npm run build`, output: `dist/parcel-frontend/browser`.
- A IaC (lásd ADR-0005) Terraform-mal automatizálja a VM provisionálást.
- A védés előtt `scripts/smoke.yaml` futtatja a teljes flow-t a publikus
  URL-en.

## Pozitív hatások

- ~5 EUR/hó-s működési költség
- Independent frontend / backend deploy
- Globális CDN-ből gyors frontend válaszidő

## Negatív hatások / kockázatok

- **R1**: VM kompromittálódás — mitigáció: SSH kulcs-alapú belépés, fail2ban,
  havi `apt upgrade`
- **R2**: Vercel URL változás review deploy-on — mitigáció: production domain
  fix
- **R3**: PostgreSQL adatvesztés — mitigáció: napi `pg_dump` cron job

## Referenciák

- [Hetzner CPX pricing](https://www.hetzner.com/cloud)
- [Vercel pricing](https://vercel.com/pricing)
- ADR-0001 (Microservice gateway pattern) — magyarázza miért 3 service
- INT-003 (Gábor) — on-prem deployment igénye
