# ParcelAPI – webes felület (ParcelFrontend)

Angular 22 egyoldalas alkalmazás a ParcelAPI csomagautomata-kezelőhöz. A böngésző
kizárólag a gatewayjel beszél (`/gateway-api/v1/**`), ugyanarról az originről.

A teljes rendszer leírása és indítása: a repó gyökerében lévő `README.md`.

## Technológia

| Terület | Megoldás |
|---|---|
| Keretrendszer | Angular 22, standalone komponensek, signalok, zone.js nélküli változásérzékelés |
| Űrlapok | Reactive Forms, kliensoldali validáció a backend szabályaival azonosan |
| Stílus | Tailwind CSS 3, saját tárolású Inter betűkészlet (@fontsource), Lucide ikonok (csak a használtak kerülnek a csomagba) |
| Útválasztás | igény szerint betöltött oldalak (lazy loading), szerepkör szerinti menü és útvonal-védelem |
| HTTP | `authInterceptor` (Bearer token csak a saját API-ra), `unauthorizedInterceptor` (401 → kiléptetés) |
| Tesztek | Vitest + jsdom (egység- és komponenstesztek), Playwright (E2E, akadálymentességi ellenőrzés axe-core-ral) |
| Minőség | ESLint (angular-eslint, sablon-akadálymentességi szabályokkal), lefedettségi küszöb 70% |

## Szerepkörök a felületen

| Oldal | ADMIN | OPERATOR | CLIENT |
|---|:-:|:-:|:-:|
| Áttekintés (dashboard) | ✓ | ✓ | – |
| Csomagok | minden csomag, minden művelet | minden csomag, törlés nélkül | saját csomagok, átvételi kód |
| Automaták | létrehozás, aktiválás | megtekintés | – |
| Ügyfelek | felvétel, módosítás, inaktiválás | felvétel, módosítás | – |
| Értesítések | bármely ügyfélé | bármely ügyfélé | saját |
| Felhasználók | ✓ | – | – |

A menü és az útvonal-védelem csak kényelmi szűrés: minden jogosultságot a backend ellenőriz.

## Fejlesztés

Előfeltétel: Node.js 22.12+ és npm.

```bash
npm ci
npm start                 # http://localhost:4200 – a /gateway-api kéréseket a proxy.conf.json a localhost:8082-re küldi
npm test                  # egységtesztek (Vitest)
npm run test:coverage     # lefedettséggel (küszöb: 70%)
npm run lint              # ESLint
npm run build             # éles build: dist/parcel-frontend/browser
npm run e2e:install       # egyszer: Playwright Chromium telepítése
npm run e2e               # E2E tesztek (álszerverrel, backend nélkül)
npm run ux:screenshots    # a dokumentáció képernyőképei → ../docs/ux/screenshots
```

Az E2E tesztek a valódi alkalmazást futtatják böngészőben; az API-hívásokat az
`e2e/mock-api.ts` állapottartó álszervere szolgálja ki a dokumentált API-szerződés
szerint (`e2e/demo-data.ts`: bővebb, rögzített időpontú demóadatok). A készlet a fő
flow-k mellett minden oldalon és a kiszállítás ablakon axe-core akadálymentességi
vizsgálatot futtat. A teljes, valódi backenddel futó ellenőrzés a `../scripts/smoke.sh`.

## Konténer

A `Dockerfile` két lépésben dolgozik: Node-dal lefordítja az alkalmazást, majd egy
Caddy webszerver-képbe másolja. A Caddy (`Caddyfile`)

- kiszolgálja a statikus fájlokat (ismeretlen útvonalon az `index.html`-t),
- a `/gateway-api/*` kéréseket a gatewayhez továbbítja,
- biztonsági fejléceket ad (CSP, HSTS, X-Frame-Options …),
- élesben a `SITE_ADDRESS` domainre automatikusan HTTPS tanúsítványt kér.

## Mappaszerkezet

```
src/app/
  app.config.ts, app.routes.ts     alkalmazás-konfiguráció, útvonalak
  api.service.ts                   típusos API-kliens (a backend szerződése szerint)
  auth.service.ts, auth.guards.ts  munkamenet, útvonal-védelem
  http.interceptors.ts             token és 401 kezelés
  models.ts                        API modellek, állapotgép, magyar címkék
  layout/                          keret: oldalsáv, fejléc
  pages/                           oldalak (csomagok, automaták, ügyfelek, …)
  shared/                          közös komponensek (modális ablak, ikon, státusz, értesítő)
src/testing/                       tesztadatok és segédfüggvények
e2e/                               Playwright tesztek, API-álszerver, demóadatok, képernyőkép-generátor
```
