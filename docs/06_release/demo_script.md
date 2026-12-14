# Bemutató forgatókönyv (10 perc)

Előkészítés (a bemutató előtt, ~5 perc): `cp .env.example .env` (kitöltve, `SPRING_PROFILES_ACTIVE=demo`),
`docker compose up -d --build --wait`, majd `./scripts/smoke.sh http://localhost:8080` – csak hibátlan
füstteszt után kezdődik a bemutató. Két böngészőablak: normál (munkatárs) és privát (ügyfél).

Demó fiókok (csak a `demo` profilban léteznek, élesben nincsenek):

| Felhasználó | Jelszó | Szerepkör |
|---|---|---|
| `admin` | `Admin123!` | ADMIN |
| `operator` | `Operator123!` | OPERATOR |
| `anna` | `Client123!` | CLIENT (Nagy Anna) |
| `bela` | `Client123!` | CLIENT (Kovács Béla) |

| # | Idő | Lépés | Mit mutatok | Elvárt eredmény |
|---|---|---|---|---|
| 1 | 0:00 | `http://localhost:8080`, belépés `operator`-ként **hibás jelszóval**, majd helyessel | érthető hibaüzenet, szerepkör szerinti kezdőoldal | „Hibás felhasználónév vagy jelszó”, majd Áttekintés |
| 2 | 0:45 | Áttekintés | forgalom, állapotok, legjobban kihasznált automaták | számok és grafikon a demó adatokból |
| 3 | 1:30 | Csomagok → **Új csomag**: `PCL-DEMO99`, feladó Kovács Béla, címzett Nagy Anna, APM-BP01, 2 kg; előbb 75 kg-mal | mezőszintű validáció | „0,01 és 50 kg között…” a mező alatt; javítás után „Csomag rögzítve” |
| 4 | 2:30 | **Úton van** → **Telephelyre érkezett** | állapotgép: csak a megengedett gombok látszanak | az idővonalon 3 esemény |
| 5 | 3:15 | **Kiszállítás automatába**: a listában látszik az automaták foglaltsága (a teli automata nem választható); APM-BP01 | kapacitás-ellenőrzés | „Átvehető”, határidő +3 nap, a foglaltság eggyel nő |
| 6 | 4:00 | Privát ablak: belépés `anna`-ként | adatszűkítés: csak a saját csomagok, nincs munkatársi menü | „Csomagjaim”, 2 menüpont |
| 7 | 4:45 | `PCL-DEMO99` → **Átvételi kód megjelenítése** | csak a címzett látja; másolás gomb | 8 karakteres kód, automata címe, határidő |
| 8 | 5:30 | **Átvétel az automatánál** előbb rossz kóddal, majd a helyessel | hibakezelés és siker | „Hibás átvételi kód.”, majd „Átvéve” |
| 9 | 6:30 | Anna: Értesítések | értesítések a csomag útjáról | „A csomagod átvehető” (kóddal) |
| 10 | 7:00 | Munkatárs ablak: a csomag **Auditnaplója** | ki, mit, mikor (a token szerinti felhasználó) | `operator` és `anna` bejegyzései |
| 11 | 7:45 | Belépés `admin`-ként → Felhasználók: új OPERATOR fiók, majd **Letiltás** | fiókkezelés | „Fiók letiltva”; a letiltott fiókkal belépés: 401 |
| 12 | 8:45 | Terminál: `docker compose stop parcel-api`, az Áttekintés oldalon Frissítés; majd `docker compose start parcel-api` | degradált működés | „A szolgáltatás átmenetileg nem érhető el…” (502) a hibadobozban; indítás után az **Újrapróbálás** gombbal helyreáll |
| 13 | 9:30 | GitHub Actions: utolsó zöld futás | minőségkapuk | backend, frontend, rendszer + Trivy: zöld ([backend](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48970795610), [frontend](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48970795601), [rendszer](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/48983287581)) |

Tartalék: ha valami nem az elvárt módon viselkedik, a `requestId` a hibaüzenetben → `docker compose logs | grep <id>`.
