# Teljesítmény

## Cél

[Q4 minőségi jellemző](../02_architecture/quality_attributes.md): a csomaglista (`GET /parcels`)
p95 válaszideje < 300 ms, hibaarány < 1%, 50 párhuzamos felhasználónál, Hetzner CPX11 VM-en
(2 vCPU, 2 GB RAM), a teljes láncon (Caddy → gateway → backend → PostgreSQL).

## Módszer

Eszköz: [k6](https://k6.io) (nyílt forráskódú). Szkript: [`scripts/load-test.js`](../../scripts/load-test.js).

```bash
docker compose up -d --build --wait            # demó profil
k6 run -e BASE_URL=http://localhost:8080 scripts/load-test.js
```

Forgatókönyv: 30 s felfutás 50 virtuális felhasználóig, 2 perc tartás, 30 s lefutás. Minden
felhasználó egyszer bejelentkezik, majd ciklusban lekéri a csomaglistát, egy csomag részleteit és
nyomkövetését, valamint az automaták listáját (olvasási terhelés, mint egy operátor műszakban).
Küszöbök a szkriptben: `http_req_duration{name:parcels}` p95 < 300 ms, `http_req_failed` < 1%; a többi
végpontra tájékoztató küszöb (p95 < 1000 ms), hogy az összesítő végpontonként is mutassa az időket, és
kiderüljön, melyik kérés a szűk keresztmetszet.

A mérés a CI-ban is fut: a [`perf-ci.yml`](../../.github/workflows/perf-ci.yml) munkafolyamat elindítja a
teljes rendszert, lefuttatja a forgatókönyvet, és az összesítőt a futás összefoglalójába, az annotációkba
és a `k6-summary` artifactba teszi. Kézzel indítható (Actions → „Terheléses mérés (k6)” → Run workflow).

## Eredmények

| Környezet | Dátum | p50 | p95 | Hibaarány | Kérés/s |
|---|---|---|---|---|---|
| Helyi gép (Docker Desktop) | [IDE KELL ADAT] | [IDE KELL ADAT] | [IDE KELL ADAT] | [IDE KELL ADAT] | [IDE KELL ADAT] |
| Hetzner CPX11 (éles) | [IDE KELL ADAT] | [IDE KELL ADAT] | [IDE KELL ADAT] | [IDE KELL ADAT] | [IDE KELL ADAT] |

A mérés kimenetét (`k6` összesítő) ide kell bemásolni, a géppel és a dátummal együtt. Ha a cél
nem teljesül, az eltérés okát és a javítást a [verification_log.md](../07_ai/verification_log.md)-be kell felvenni.

## Felület

Éles build: kezdő csomag ≈360 kB (tömörítve ≈93 kB), az oldalak lustán töltődnek be (7–34 kB / oldal).
Forrás: `npm run build` kimenete; a költségvetés (500 kB) túllépése a CI-ban hibát okoz.
