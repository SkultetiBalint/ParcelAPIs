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
| GitHub Actions futtató (`perf-ci.yml`; 4 vCPU AMD EPYC 9V74, 15 GB RAM; a terhelő és a rendszer ugyanazon a gépen) | 2026-12-12 | 3,9 ms | 9,3 ms | 0,00% | 163,8 |
| Hetzner CPX11 (éles) | – | – | – | – | – |

Az éles környezetben nem készült mérés, mert éles telepítés nem történt (a követelmény nem írja elő). A
célérték a CPX11-re szól, ezért a CI-ban mért érték iránymutató: a futtató erősebb, viszont ott a
terhelést előállító k6 is ugyanazon a gépen fut.

Futás: [48981045236](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48981045236) (commit `2274ecd`): 3 perc alatt 29 573 kérés, egy sem
hibás; a szkript minden küszöbe teljesült. A p50 és a p95 az összes kérésre vonatkozik, végpontonként:

| Végpont | medián | p95 | p99 | max |
|---|---|---|---|---|
| `GET /parcels` (csomaglista) | 6,1 ms | 11,9 ms | 17,3 ms | 101,5 ms |
| `GET /parcels/{id}/trackings` | 3,7 ms | 8,4 ms | 13,7 ms | 58,0 ms |
| `GET /parcels/{id}` | 3,3 ms | 7,7 ms | 12,5 ms | 32,1 ms |
| `GET /apms` | 2,6 ms | 6,6 ms | 10,5 ms | 27,0 ms |

A célérték (a csomaglista p95-e 300 ms alatt) teljesül: 11,9 ms.

## Szűk keresztmetszet

A csomaglista a leglassabb kérés (medián 6,1 ms, a többi végponté 2,6–3,7 ms), és ez az egyetlen,
amelynek a költsége az adat mennyiségével nő: a végpont nem lapoz, minden kérésnél a felhasználó
összes látható csomagját (a demó adatokban 39-et) betölti és visszaadja. A mostani adatmennyiségnél
ez messze a cél alatt marad, sok ezer csomagnál viszont a lista mérete határozná meg a válaszidőt.
A javítás iránya a szerveroldali lapozás és szűrés ([tech_debt.md](../02_architecture/tech_debt.md)).

A mérés nem vitte telítésbe a rendszert (0% hiba), ezért a terhelhetőség felső határát nem mutatja
meg; ehhez a virtuális felhasználók számát lépcsőzetesen kellene emelni, amíg a p95 vagy a hibaarány
át nem lépi a küszöböt.

## Felület

Éles build: kezdő csomag ≈360 kB (tömörítve ≈93 kB), az oldalak lustán töltődnek be (7–34 kB / oldal).
Forrás: `npm run build` kimenete; a költségvetés (500 kB) túllépése a CI-ban hibát okoz.
