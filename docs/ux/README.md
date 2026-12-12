# UX – felhasználói útvonalak, képernyők, állapotok

| Dokumentum | Tartalom |
|---|---|
| [journeys.md](journeys.md) | a 3 fő user flow (cél, előfeltétel, lépések, siker kritérium), hibahelyzetek, üres állapotok, edge case-ek, UX-mérőszámok |
| [screens.md](screens.md) | képernyőleltár S01–S10: útvonal, szerepkör, állapotok (betöltés / üres / hiba / siker), képernyőképek, tesztek |
| [design_system.md](design_system.md) | színek és kontrasztértékek, tipográfia, komponensek, mikroszöveg-szabályok, akadálymentesség |
| [diagrams/pageflow.png](diagrams/pageflow.png) | oldalfolyam (forrás: [pageflow.mmd](diagrams/pageflow.mmd)) |
| [screenshots/](screenshots/) | képernyőképek a valódi felületről; a `__error` és `__empty` utótagú képek a hiba- és üres állapotok |

![Oldalfolyam](diagrams/pageflow.png)

## A képernyőképekről

- A képek a **valódi Angular alkalmazásról** készültek (`ng serve`, ugyanaz a forráskód, amiből a
  `web` konténer épül), Chromiumban, 1440 × 900-as ablakban; a mobilnézet 390 × 844-es.
- Az adatokat a végponttól végpontig tesztek **álszervere** adja (`ParcelFrontend/e2e/mock-api.ts`
  és `e2e/demo-data.ts`), amely a ParcelAPI `/api/v1` szerződését követi. A szövegek (nyomkövetés,
  értesítések, hibaüzenetek) a backend valódi üzeneteivel egyeznek. Az óra rögzített
  (2026-11-13 10:30, Budapest), így a képek bármikor ugyanígy előállíthatók:

  ```bash
  cd ParcelFrontend
  npm ci
  npx playwright install chromium   # első alkalommal
  npm run ux:screenshots            # → docs/ux/screenshots/*.png
  ```

- A hibaállapotokat a megfelelő API-válasz idézi elő (pl. a gateway 502-es válasza, a megtelt
  automata 400/2003-as válasza). A képernyő ugyanaz, mint amit a valódi hiba esetén a felhasználó lát.
- [IDE KELL ADAT: ha a leadás előtt a teljes rendszerről (`docker compose up`, demó adatok) is
  készül képernyőkép, ide kerül a link és a dátum.]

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
