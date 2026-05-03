# ADR-0003 — Tailwind CSS és Angular standalone komponensek a frontenden

| Mező | Érték |
|---|---|
| Státusz | Elfogadva |
| Dátum | 2026-04-28 |
| Döntéshozó | Skulteti Bálint |

## Kontextus

Az első verzióban a frontend custom CSS-szel és NgModule-okkal készült. A felhasználói
visszajelzés alapján (és saját kritika alapján is) a UI elavultnak hatott:
- Nem volt komponens-könyvtár, minden oldal újra-implementálta a kártyát, gombot, formot.
- Nem voltak ikonok, az állapotokat csak szöveges címkék jelezték.
- A validációs hibák nem jelentek meg a felhasználónak.
- A toast/notification rendszer hiányzott.

## Döntés

**Tailwind CSS + Lucide ikonok + Angular 19 standalone komponensek** kombinációval
újraírjuk a frontendet. Custom CSS osztályok (pl. `.btn-primary`, `.card`, `.form-input`)
a `@layer components` blokkban definiálva, így konzisztens, újrahasználható UI primitive-ek.

## Indoklás

### Tailwind előnyei

- **Utility-first**: gyors prototipizálás, sok-sok osztályból összerakható, ami csak kell.
- **Tervezett tokenek**: a `tailwind.config.js`-ben definiált színpaletta (brand, accent,
  ink, success, warning, danger) végig konzisztens marad.
- **Kis bundle méret**: csak a használt osztályok kerülnek a CSS-be (PurgeCSS
  automatikus).
- **Responsive utilities**: `sm:`, `md:`, `lg:` prefix-ek olvashatóvá teszik a
  breakpoint-okat.

### Standalone komponensek (Angular 14+)

- **NgModule eltávolítása**: kevesebb boilerplate, a komponens önmagában `imports:`
  tömbbel deklarálja a függőségeit.
- **Tree-shaking barát**: csak a tényleg használt funkcionalitás kerül a buildbe.
- **Modernebb fejlesztői élmény**: signals (Angular 16+) és `@if`/`@for` szintaxis
  (Angular 17+) támogatott.

### Lucide ikonok

- **MIT licenc**: szabadon használható szakdolgozatban és kereskedelmi célra.
- **Konzisztens stílus**: minden ikon ugyanazzal a stroke-szélességgel.
- **Kis méret**: csak a tényleg importált ikonok kerülnek a buildbe.

## Hátrányok

- **Tailwind tanulási görbe**: a sok-sok utility osztály nevét meg kell tanulni.
  Mitigáció: a fő komponens-osztályok (`.btn`, `.card`, `.form-input`) absztrahálják.
- **Inline templatek hosszúak lehetnek**: az inline `template` mező nagy bekezdésekben
  is szétfolyhat. Mitigáció: tudatos formázás, a logika pedig külön komponensekbe
  szervezett (`StatCardComponent`, `StatusBadgeComponent`, stb.).
- **Lucide peer dependency**: a verzió a default `^0.460.0`-ra Angular 19-cel nem ment,
  `^0.469.0`-ra váltottam, plusz `.npmrc`-ben `legacy-peer-deps=true`. Ez egy
  workaround, de stabil.

## Alternatívák

### Angular Material

**Előnyei**: hivatalos Google design system, sok kész komponens.
**Hátrányai**: a Material look túl "Google", nehezen testreszabható, a régi Material
2 és új Material 3 közötti váltás zűrös.

### PrimeNG

**Előnyei**: gazdag enterprise-szerű komponenskönyvtár (data table, chart).
**Hátrányai**: a stílusa enterprise, a frontend hangulata pedig fiatal/modern;
testreszabás szintén nem triviális.

### Bootstrap (NG-Bootstrap)

**Előnyei**: ismerős, sok dokumentáció.
**Hátrányai**: 2010-es évek esztétikája, "Bootstrap-look" felismerhető.

**Miért Tailwind**: a custom design rendszer hagyományát megőrizte (saját színek, saját
spacing), de utility osztályokra bízta a részleteket. Így minden komponens egyedileg
néz ki, mégis konzisztens.

## Következmények

- `package.json`-be került `tailwindcss`, `postcss`, `autoprefixer` (devDependencies),
  `lucide-angular` (dependencies).
- `tailwind.config.js` és `postcss.config.js` a frontend gyökérben.
- `src/styles.css`-ben `@tailwind base; components; utilities` direktívák.
- Az `app.config.ts` `provideAnimations()` és `LucideAngularModule` provider-eket
  ad meg a standalone setup-nak.
- Minden oldal-komponens `imports: [LucideAngularModule, ...]` formában importálja
  a függőségeit.
- A korábbi `templateUrl`/`styleUrl` mezők inline `template`-té alakultak, az orphan
  HTML/CSS fájlok törölve lettek.

## Referenciák

- [Tailwind CSS Documentation](https://tailwindcss.com/docs)
- [Lucide Angular](https://lucide.dev/guide/packages/lucide-angular)
- [Angular Standalone Components](https://angular.dev/guide/components/importing)
- INT-002 (Anna, magánügyfél) — vizuálisan kiemelt pickup kód igénye
- INT-005 (Tamás, üzemeltető) — szín szerinti kapacitás-vizualizáció igénye
