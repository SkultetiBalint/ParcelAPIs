# GUI / UX dokumentáció

A ParcelAPI felhasználói felületének (Angular, magyar nyelvű, reszponzív webalkalmazás) GUI/UX-csomagja
a kurzus GUI/UX-bekérésének szerkezetében. A képernyő-azonosítók (S01–S10) a pageflow-ban, a képernyő-leírásban,
a képernyőképeken és a journey-kben ugyanazok.

| # | Elem | Fájl |
|---|---|---|
| 1 | Pageflow / képernyő-térkép (▶ belépési pont, ♦ modális ablak, 🔒 bejelentkezés nélkül elérhető) | [pageflow.png](pageflow.png), forrás: [pageflow.mmd](pageflow.mmd) (Mermaid), [pageflow.svg](pageflow.svg) |
| 2 | Képernyőképek: minden képernyő fő állapota asztali (`_desktop`, 1440 × 900) és mobil (`_mobil`, 390 × 844) nézetben, további állapotok (`__loading`, `__empty`, `__error`, `__success`) | [screenshots/](screenshots/) – áttekintés: [screens.md](screens.md#képernyőképek-és-tesztek) |
| 3 | Képernyő-leírás táblázat (id, nev, cel, belepesi_pont, auth_szukseges, fo_interakciok, adatforrasok, validaciok, kezelt_allapotok, a11y) | [screens.csv](screens.csv), olvasható formában: [screens.md](screens.md) |
| 4 | User journey – a top 3 felhasználói feladat (persona, belépési pont, lépések hibaággal, sikerkritérium, időtartam), hibahelyzetek, üres állapotok | [journeys.md](journeys.md) |
| 5 | Design rendszer: komponensek, paletta hex kódokkal, tipográfia, térközök, ikonok, sötét mód, töréspontok | [design_system.md](design_system.md) |
| 6 | Tervezési artifactok (opcionális): a fejlesztés elején készült vázlatok és az eltérések | [`wireframes/`](../../wireframes/README.md), lásd lent |
| 7 | Képernyőfelvétel az F1 journey-ről (32 mp) | [journey1.mp4](journey1.mp4) |
| 8 | Önértékelés | [self_assessment.md](self_assessment.md) |
| 9 | Iparági inspiráció (opcionális) | nem készült külön; a hasonló szolgáltatások áttekintése a szakdolgozat területi áttekintésében van |

![Oldalfolyam](pageflow.png)

## Beadási checklist

- [x] pageflow.png + szerkeszthető forrás (pageflow.mmd)
- [x] Minden képernyőhöz screenshot a screenshots/ mappában, S## konvencióval (asztali és mobil)
- [x] screens.csv minden képernyőre kitöltve
- [x] journeys.md – top 3 user journey
- [x] design_system.md
- [x] self_assessment.md táblázat + szövegrész
- [x] (Ajánlott) screen recording a fő journey-ről: journey1.mp4
- [x] (Opcionális) mockup: wireframes/ és az eltérések leírása
- [ ] (Opcionális) inspirations – nem készült
- [x] PR megnyitva docs(ux): GUI/UX dokumentáció címmel

## A képernyőképekről

- A képek a **valódi Angular alkalmazásról** készültek (`ng serve`, ugyanaz a forráskód, amiből a
  `web` konténer épül), Chromiumban, 1440 × 900-as (asztali) és 390 × 844-es (mobil) ablakban,
  1-es pixelaránnyal.
- Az adatokat a végponttól végpontig tesztek **álszervere** adja (`ParcelFrontend/e2e/mock-api.ts`
  és `e2e/demo-data.ts`), amely a ParcelAPI `/api/v1` szerződését követi. A szövegek (nyomkövetés,
  értesítések, hibaüzenetek) a backend valódi üzeneteivel egyeznek. Az óra rögzített
  (2026-11-13 10:30, Budapest), így a képek és a videó bármikor ugyanígy előállíthatók:

  ```bash
  cd ParcelFrontend
  npm ci
  npx playwright install chromium   # első alkalommal
  npm run ux:screenshots            # → docs/ux/screenshots/*.png és docs/ux/journey1.webm
  ffmpeg -i ../docs/ux/journey1.webm -c:v libx264 -pix_fmt yuv420p -an ../docs/ux/journey1.mp4
  ```

- A hibaállapotokat a megfelelő API-válasz idézi elő (pl. a gateway 502-es válasza, a megtelt
  automata 400/2003-as válasza), a betöltési állapotot a válasz késleltetése. A képernyő ugyanaz,
  mint amit a valódi hiba vagy lassú válasz esetén a felhasználó lát.
- A teljes rendszer (négy konténer, valódi backend és adatbázis) működését a CI füsttesztje és
  terheléses mérése igazolja ([test_report.md](../04_quality/test_report.md)).

## Kapcsolat a korábbi tervekkel

A [`wireframes/`](../../wireframes/README.md) mappa a fejlesztés elején készült vázlatokat
tartalmazza (fő flow, üres állapot, hibaállapot, űrlap-validáció, dashboard). A megvalósítás ezektől
az alábbiakban tér el:

| Wireframe | Megvalósítás | Eltérés oka |
|---|---|---|
| 01 fő flow: az átvételi kód a munkatárs nézetében is látszik | a kódot csak a címzett ügyfél látja (S06) | biztonság: a kód birtoklása = jogosultság az átvételre ([threat_model.md](../05_security_ops/threat_model.md)) |
| 03 hibaállapot: angol rendszerüzenet a toastban („Invalid pickup code”) | magyar, teendőt is mondó üzenet (S04 átvétel, S05) | mikroszöveg-szabályok ([design_system.md](design_system.md#mikroszöveg)) |
| 04 űrlap: a Létrehozás gomb tiltott, amíg hibás mező van | a gomb aktív, beküldéskor minden hibás mező megjelölődik | a tiltott gomb nem mondja meg, mi a baj; a billentyűzetes és képernyőolvasós használat is egyszerűbb |
| 05 dashboard: 4 kártya | 8 számláló (telített automaták, ügyfelek, értesítések is), az automaták oldalán „közel telített (≥ 80%)” jelzés | operátori és üzemeltetői interjú ([001](../interviews/001-bence-logisztikai-operator.json), [005](../interviews/005-tamas-automata-uzemeltetö.json)): élő hálózati kép, 80% feletti kihasználtság jelzése |
