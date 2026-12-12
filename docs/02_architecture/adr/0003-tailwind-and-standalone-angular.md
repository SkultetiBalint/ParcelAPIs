# ADR-0003 – Angular standalone komponensek, signalok, zoneless; Tailwind CSS

| Mező | Érték |
|---|---|
| Dátum | 2026-04-28 (módosítva: 2026-11-13) |
| Státusz | Elfogadva |
| Döntéshozó | Skulteti Bálint |

## Kontextus

Az Angular 19-es felület támogatása lejárt, a `lucide-angular` csomag peer-függősége miatt
`legacy-peer-deps` kellett, a Google Fonts külső hívás volt (és a CSP-t is lazítani kellett volna),
az oldalak egy része beégetett `http://localhost:8082` címet használt, és a sablonok nagy része inline volt.

## Döntés

- **Angular 22** standalone komponensekkel, signalokkal és **zone.js nélküli** változásérzékeléssel;
  Reactive Forms; lazy-loaded oldalak; funkcionális HTTP interceptorok.
- **Tailwind CSS 3.4** a meglévő design tokenekkel (`tailwind.config.js`), közös komponensosztályok a `styles.css`-ben.
- Ikonok: a `lucide` csomag nyers ikonadatai egy saját, 40 soros `IconComponent`-tel – csak a használt ikonok kerülnek a csomagba.
- Betűkészlet: `@fontsource/inter` (saját tárolás, latin + latin-ext a magyar ő/ű miatt).
- Tesztelés: Vitest (Angular CLI alapértelmezés) és Playwright.

## Alternatívák

1. **Maradni Angular 19-en** – nincs migrációs munka, de lejárt támogatás és peer-függőségi kerülőút.
2. **Tailwind 4** – új konfigurációs modell, sok osztály átnevezése; a v3 a CLI-vel működik (PoC: `ng build` Tailwind 3-mal, [verification_log.md](../../07_ai/verification_log.md) V-04).
3. **`@lucide/angular` komponenscsomag** – kényelmes, de ikononként külön lefordított komponenst hoz:
   mérés szerint a kezdő csomag 530 kB lett (budget: 500 kB); a saját ikonkomponenssel 360 kB.

## Következmények

- \+ Nincs `legacy-peer-deps`; a függőségek a támogatott verziókon vannak.
- \+ Kisebb kezdő csomag (≈360 kB nyers, ≈93 kB tömörítve), külső CDN-hívás nélkül.
- \+ A sablonok külön `.html` fájlokban, egyértelmű felelősségekkel.
- − Zoneless módban minden megjelenített állapotnak signalnak kell lennie (kódolási szabály).

## Ellenőrzés

`npm run build` költségvetés-ellenőrzéssel (initial < 500 kB), 101 egység-/komponensteszt, 14 E2E teszt
axe-core akadálymentességi ellenőrzéssel, ESLint (angular-eslint, sablon-a11y szabályok) – mind a
`frontend-ci.yml`-ben.
