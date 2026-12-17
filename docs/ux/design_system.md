# Design rendszer

| Szempont | Döntés |
|---|---|
| UI- és komponenskönyvtár | Tailwind CSS 3.4 ([ADR-0003](../02_architecture/adr/0003-tailwind-and-standalone-angular.md)); külső komponenskönyvtár nincs, a gombok, kártyák, űrlapmezők saját Tailwind-osztályok, a modális ablak, a toast, a jelvény saját Angular standalone komponens |
| Design tokenek (forrás) | `ParcelFrontend/tailwind.config.js` (színek, árnyékok, animációk) és `ParcelFrontend/src/styles.css` (komponensosztályok); Figma-terv nincs, a korai vázlatok a [`wireframes/`](../../wireframes/README.md) mappában |
| Ikonkészlet | Lucide (`lucide` csomag), helyben, `svg[appIcon]` direktívával |
| Sötét mód | nem támogatott (a Tailwind `darkMode: 'class'` be van állítva, de sötét változat nem készült) |
| Alapegység és rács | 4 px (a Tailwind térközskálája: 4, 8, 12, 16, 24, 32 px …); kártyán belül 16–24 px, oldalszélen 16 / 24 / 40 px (mobil / tablet / asztali) |
| Legnagyobb tartalomszélesség | 1280 px (`max-w-7xl`) |

Az oldalak csak ezeket a tokeneket és osztályokat használják, egyedi színkódot nem.

## Színek és kontraszt

Szerepek szerinti paletta:

| Szerep | Token | Hex |
|---|---|---|
| primary (elsődleges gomb, link, aktív menü) | `brand-700` | `#1a61d2` |
| secondary (másodlagos gomb) | fehér háttér, `ink-700` szöveg, `ink-200` keret | `#ffffff` / `#41495d` / `#d5d9e2` |
| accent (a fő teendő, pl. átvétel) | `accent-700` | `#c2410c` |
| success | `success-700` / `success-50` | `#047857` / `#ecfdf5` |
| warning | `warning-800` / `warning-50` | `#92400e` / `#fffbeb` |
| error | `danger-700` / `danger-50` | `#b91c1c` / `#fef2f2` |
| surface (kártyák, modális ablak) | fehér, `ink-100` kerettel | `#ffffff` / `#eceef2` |
| háttér (oldal) | `ink-50` | `#f6f7f9` |
| text (fő / másodlagos) | `ink-900` / `ink-600` | `#1f2433` / `#505a73` |

Részletesen, használat szerint:

| Token | Érték | Szerep |
|---|---|---|
| `brand-700` | `#1a61d2` | elsődleges gomb, link, aktív menüpont szövege |
| `brand-50` | `#eff8ff` | aktív menüpont és kiválasztott sor háttere, info jelvény |
| `accent-700` | `#c2410c` | az átvétel gombja (a fő teendő kiemelése) |
| `ink-900` | `#1f2433` | címsorok, fő szöveg |
| `ink-600` | `#505a73` | másodlagos szöveg, időbélyegek |
| `success-700` / `success-50` | `#047857` / `#ecfdf5` | „Átvehető”, „Átvéve”, sikeres művelet |
| `accent-800` / `accent-50` | `#9a3412` / `#fff7ed` | „Telephelyen” jelvény |
| `warning-800` / `warning-50` | `#92400e` / `#fffbeb` | „Visszaküldve” jelvény, közel telített automata |
| `danger-700` / `danger-50` | `#b91c1c` / `#fef2f2` | hibaüzenet, mezőhiba, törlés |

A szöveg és a háttér kontrasztaránya (WCAG 2.1 képlet szerint számolva; AA követelmény: 4,5:1):

| Párosítás | Arány |
|---|---|
| fehér szöveg `brand-700` gombon | 5,70 : 1 |
| fehér szöveg `accent-700` gombon | 5,18 : 1 |
| `ink-900` fehéren | 15,46 : 1 |
| `ink-600` fehéren | 6,88 : 1 |
| `danger-700` fehéren (mezőhiba) | 6,47 : 1 |
| `danger-700` `danger-50`-en (hibadoboz) | 5,91 : 1 |
| `success-700` `success-50`-en (állapotjelvény) | 5,21 : 1 |
| `brand-700` `brand-50`-en (aktív menüpont) | 5,30 : 1 |

A korábbi `brand-600` gombszín fehér szöveggel csak 4,29 : 1 volt; az axe-core teszt jelezte, ezért
lett a gomb `brand-700` ([E2E akadálymentességi teszt](../../ParcelFrontend/e2e/app.spec.ts)).

Az állapotot soha nem csak a szín jelzi: a jelvényen mindig ott a szöveg („Átvehető”, „Lejárt”),
a linkek alá vannak húzva.

## Tipográfia

- Betűtípus: **Inter** (latin és latin-ext, hogy az ő/ű is ugyanabból a fontból jöjjön), helyben
  kiszolgálva (`@fontsource/inter`), külső betűtípus-szolgáltatás nélkül.
- Méretskála (a Tailwind alapskálája): 12 px (`text-xs`: címkék, jelvények, mezőhibák), 14 px
  (`text-sm`: törzsszöveg, gombok, űrlapmezők), 16 px (`text-base`), 18–20 px (kártyacímek),
  24 / 30 px (`text-2xl` / `text-3xl`: oldalcím mobilon / asztalon), 36 px (a bejelentkezési oldal címe).
- Betűvastagság: 400 (szöveg), 500 (gombok, címkék, menü), 600 (kártya- és szakaszcímek), 700 (oldalcímek, átvételi kód).
- Csomagszám, automata kód, átvételi kód: monospace, nagybetűs, a kód betűközzel.
- Dátum és idő: `ÉÉÉÉ.HH.NN. óó:pp`, a böngésző időzónájában (a szerver UTC-t küld, `UtcDatePipe`).
- Szám: magyar formátum (`1,40 kg`), `LOCALE_ID = hu-HU`.

## Komponensek

| Komponens | Hol | Viselkedés |
|---|---|---|
| Gombok: `btn-primary`, `btn-secondary`, `btn-accent`, `btn-danger`, `btn-ghost` | minden oldal | egy képernyőn egy elsődleges gomb; művelet közben tiltott; ikon + szöveg |
| Kártya: `card`, `card-header`, `card-body` | listák, részletek | |
| Állapotjelvény: `app-status-badge` | listák, részletek | szín + pont + szöveg, az állapotgép minden állapotára |
| Számláló: `app-stat-card` | S03 | cím, érték, kiegészítő szöveg, ikon |
| Modális ablak: `app-modal` | űrlapok, megerősítés | `role="dialog"`, `aria-modal`, cím `aria-labelledby`-jal; fókusz bent marad, Esc és háttér zár, bezáráskor a fókusz visszatér |
| Visszajelzés: toast (`ToastService`) | műveletek után | siker: `aria-live="polite"`, hiba: `role="alert"`; 4,5 mp, bezárható |
| Hibadoboz | S03, S09 betöltési hiba | `role="alert"`, cím + szerver üzenete + **Újrapróbálás** |
| Üres állapot: `app-empty-state` | listák | ikon, cím, egy mondat a teendőről |
| Helykitöltő: `skeleton` | betöltés | `aria-hidden`, a lista `aria-busy` |
| Űrlapmező: `form-label`, `form-input`, `form-select`, `form-error`, `form-hint` | űrlapok | hibánál piros keret, `aria-invalid`, a hiba `aria-describedby`-jal kötve |
| Ikonok: `svg[appIcon]` (Lucide) | mindenhol | dekorációként `aria-hidden`; ikon-only gombnak `aria-label` |

## Mikroszöveg

1. **Magyarul, tegezve, a felhasználó nyelvén.** „Válassz automatát.”, nem „apmId must not be null”.
2. **Mi történt + mit tegyen.** „Az automata megtelt: APM-BP01. Válassz másik automatát.”
3. **Technikai részlet nem jut ki:** nincs HTTP-kód, osztálynév, stack trace. Váratlan hibánál a
   kérésazonosítóra hivatkozik az üzenet, amellyel a napló visszakereshető ([observability.md](../05_security_ops/observability.md)).
4. **Biztonsági okból azonos üzenet** a hibás jelszóra és az ismeretlen felhasználóra.
5. **A mező alatt a formátum** („Formátum: PCL- előtag, utána 3–30 nagybetű, szám vagy kötőjel.”),
   hibánál ugyanott a hiba – a szem nem ugrál.
6. **Gombfelirat = a művelet:** „Kiszállítás”, „Átvétel megerősítése”, nem „OK”.

## Elrendezés és reszponzivitás

- Töréspontok (a Tailwind alapértékei): `sm` 640 px, `md` 768 px, `lg` 1024 px, `xl` 1280 px. A felület
  három formfaktort kezel: mobil < 640 px, tablet 640–1023 px, asztali ≥ 1024 px.
- 1024 px felett állandó oldalsáv, alatta fejléc hamburger menüvel (S02).
- A csomagoldal 1024 px felett kéthasábos (lista + részletek), alatta egymás alatti.
- Az oldalak tartalma legfeljebb 1280 px széles.
- Mobilnézet ellenőrizve 390 × 844-es kijelzőn: minden képernyőről van mobil képernyőkép ([screens.md](screens.md#képernyőképek-és-tesztek)), pl. a megnyitott menü: [S02 mobil](screenshots/S02_alkalmazaskeret_mobil.png).
