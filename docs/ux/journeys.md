# Fő felhasználói útvonalak (user journey-k)

A három legfontosabb felhasználói feladat lépésről lépésre. A journey-k a [personákból és az MVP
story-kból](../01_product/scope_contract.md) indulnak, a valódi felületet írják le; a képernyő-azonosítók
a [screens.md](screens.md) és a [pageflow](pageflow.png) szerintiek. Az F1 útvonalról videó is készült:
[journey1.mp4](journey1.mp4) (32 mp, a felület a végponttól végpontig tesztek álszerverével fut).

A „Mért időtartam” sorban a kattintások és a kitöltött mezők száma a felületből számolt pontos érték;
az idő becslés egy, a felületet először használó, de a feladatot ismerő felhasználóra.

## F1 – Operátor: csomag rögzítése és kiszállítása automatába

| | |
|---|---|
| **Persona** | Bence, logisztikai operátor ([INT-001](../interviews/001-bence-logisztikai-operator.json)), aki a beérkezett csomagot gyorsan és hibátlanul akarja az automatába juttatni. |
| **Story** | US-2, US-3 |
| **Belépési pont** | böngészőben a rendszer címe (`/`) → bejelentkezés (S01) |
| **Előfeltételek** | operátori vagy adminisztrátori fiók; a feladó és a címzett aktív ügyfél; van aktív automata szabad hellyel |
| **Sikerkritérium** | a csomag „Átvehető”, az automata foglaltsága eggyel nőtt, a címzett értesítést kapott (benne az átvételi kód és a határidő), a nyomkövetésben és az auditnaplóban minden lépés megjelent |
| **Mért időtartam (kb.)** | 13 kattintás és 4 kitöltött szövegmező; kb. 60 másodperc |
| **Automata teszt** | `e2e/app.spec.ts` – „operátor: csomag rögzítése, szállítás, kiszállítás automatába és átvétel”; backend: `ParcelLifecycleIT.happyPath…` |

| # | Képernyő | A felhasználó | Rendszerválasz | Hibaág |
|---|---|---|---|---|
| 1 | S01 | beírja a felhasználónevét és a jelszavát, „Belépés” | az Áttekintés (S03) nyílik meg, a menüben a munkatársi oldalak | hibás adat: „Hibás felhasználónév vagy jelszó”, a jelszó törlődik ([képernyőkép](screenshots/S01_bejelentkezes__error.png)); sok próbálkozás után 429 |
| 2 | S03 → S04 | a menüben a „Csomagok” pontra kattint | a csomaglista és a kiválasztott csomag részletei ([képernyőkép](screenshots/S04_csomagok_desktop.png)) | a backend nem érhető el: hibadoboz „Újrapróbálás” gombbal |
| 3 | S04 | „Új csomag”, majd kitölti: csomagszám, feladó, címzett (aktív ügyfelek listájából), cél automata, súly, méret; „Rögzítés” | a csomag „Rögzítve” állapotban kiválasztva, zöld visszajelzés ([képernyőkép](screenshots/S04_csomagok__success.png)) | hibás mezőnél minden hibás mező piros, alatta magyar magyarázat ([képernyőkép](screenshots/S04_uj_csomag__error.png)); foglalt csomagszám: 409, az űrlap nyitva marad |
| 4 | S04 | „Úton van”, majd „Telephelyre érkezett” | csak az állapotgép szerint megengedett gombok látszanak; a nyomkövetés új eseményekkel bővül | párhuzamos módosítás: 409/2006, „Frissítsd az oldalt” |
| 5 | S04 → S05 | „Kiszállítás automatába”, kiválasztja az automatát | a listában minden automata foglaltsága látszik, a teli automata nem választható ([képernyőkép](screenshots/S05_kiszallitas_modal_desktop.png)) | – |
| 6 | S05 → S04 | „Kiszállítás” | az állapot „Átvehető”, a határidő +3 nap, az ablak bezárul | ha az automata közben megtelt: 400/2003, az ablak nyitva marad, másik automata választható ([képernyőkép](screenshots/S05_kiszallitas_modal__error.png)) |

## F2 – Címzett ügyfél: értesítéstől az átvételig

| | |
|---|---|
| **Persona** | Anna, magánügyfél ([INT-002](../interviews/002-anna-magan-ugyfel.json)), aki „a pickup kódot egyetlen helyen, vizuálisan kiemelten” szeretné látni. |
| **Story** | US-4 |
| **Belépési pont** | böngészőben a rendszer címe (`/`) → bejelentkezés (S01); a kezdőoldala a „Csomagjaim” (S06) |
| **Előfeltételek** | ügyfélfiók, amely a csomag címzettjéhez tartozik; a csomag „Átvehető” |
| **Sikerkritérium** | az ügyfél a kódot egy helyen, kiemelve, az automata címével és a határidővel együtt látja; a helyes kóddal az átvétel sikerül, a feladó értesítést kap |
| **Mért időtartam (kb.)** | 7 kattintás és 3 kitöltött szövegmező; kb. 40 másodperc |
| **Automata teszt** | `e2e/app.spec.ts` – „ügyfél: csak saját csomagok, átvételi kód lekérése…”; backend: `ParcelScopingIT`, `ParcelLifecycleIT` |

| # | Képernyő | A felhasználó | Rendszerválasz | Hibaág |
|---|---|---|---|---|
| 1 | S01 → S06 | belép | a „Csomagjaim” nézet csak a saját csomagokkal; munkatársi menüpont nincs | munkatársi oldal mélylinkje: átirányítás a saját kezdőoldalra |
| 2 | S09 | a menüben az „Értesítések” pontra kattint | olvasatlanul, kiemelve: „A csomagod átvehető” – automata, cím, kód, határidő ([képernyőkép](screenshots/S09_ertesitesek_desktop.png)) | nincs értesítés: „Nincs értesítés” ([képernyőkép](screenshots/S09_ertesitesek__empty.png)) |
| 3 | S09 → S06 | „Csomag megnyitása” | a csomag részletei a saját nézetben | – |
| 4 | S06 | „Átvételi kód megjelenítése”, majd igény szerint másolás | nagy, jól olvasható kód, másolás gomb, automata és határidő ([képernyőkép](screenshots/S06_ugyfel_atveteli_kod_desktop.png)); a kódot csak a címzett kérheti le | a feladó nem kap kódot; idegen csomag: 404 |
| 5 | S06 | az automatánál vagy az „Átvétel az automatánál” gombbal megadja a kódot (kis- és nagybetű mindegy), „Átvétel megerősítése” | az állapot „Átvéve”, az életciklus lezárul, a feladó értesítést kap | hibás kód: „Hibás átvételi kód.”, az ablak nyitva marad ([képernyőkép](screenshots/S04_atvetel__error.png)); lejárt határidő: 400/2007 |

## F3 – Adminisztrátor: új ügyfél és bejelentkezési fiók (onboarding)

| | |
|---|---|
| **Persona** | Gábor, IT-vezető és a rendszer adminisztrátora ([INT-003](../interviews/003-gabor-it-vezeto.json)), aki egy új ügyfélnek saját belépést akar adni. |
| **Story** | US-6 |
| **Belépési pont** | böngészőben a rendszer címe (`/`) → bejelentkezés (S01) adminisztrátorként |
| **Előfeltételek** | adminisztrátori fiók |
| **Sikerkritérium** | az ügyfél megjelenik a listában, és a hozzá kötött CLIENT fiókkal belépve csak a saját csomagjait látja |
| **Mért időtartam (kb.)** | 9 kattintás és 8 kitöltött mező; kb. 2 perc |
| **Automata teszt** | `other-pages.spec.ts` (ügyfelek, felhasználók), `ClientServiceTest`, `UserServiceTest`; jogosultság: `SecurityIT` |

| # | Képernyő | A felhasználó | Rendszerválasz | Hibaág |
|---|---|---|---|---|
| 1 | S01 → S03 | belép adminisztrátorként | az Áttekintés, a menüben a „Felhasználók” ponttal | – |
| 2 | S08 | „Ügyfelek” → „Új ügyfél”: név, cím, irányítószám, város, telefon, e-mail; „Létrehozás” | az ügyfél megjelenik a listában, zöld visszajelzés ([képernyőkép](screenshots/S08_ugyfelek_desktop.png)) | foglalt e-mail: „Ezzel az e-mail címmel már van ügyfél.”; hibás mező: mezőszintű hiba |
| 3 | S10 | „Felhasználók” → „Új fiók”: felhasználónév, jelszó, szerepkör (CLIENT), ügyfél; „Létrehozás” | a fiók megjelenik a táblázatban ([képernyőkép](screenshots/S10_felhasznalok_desktop.png)) | CLIENT szerepkörnél ügyfél nélkül: „Ügyfél fiókhoz ügyfelet kell választani.”; egy ügyfélhez egy fiók |
| 4 | – | a belépési adatokat a szervezet saját csatornáján átadja | a rendszer nem küld jelszót e-mailben | – |

Kilépés az ügyfélkapcsolatból: az ügyfél inaktiválása megerősítő ablak után a fiókját is letiltja,
a már kiadott tokenje azonnal érvénytelen (`AuthIT.disabledUserCannotLogIn…`).

## Hibahelyzetek

A domain tíz tipikus hiba- és üres helyzete; mindegyik kezelve van. A hibaüzenetek magyarul,
teendőt is mondva szólnak; technikai részlet (stack trace, SQL, osztálynév) nem jut a felületre
([error_handling.md](../03_design/error_handling.md)).

| # | Helyzet | Mit lát a felhasználó | Helyreállítás | Bizonyíték |
|---|---|---|---|---|
| H1 | Hibás jelszó / ismeretlen felhasználó | „Hibás felhasználónév vagy jelszó” (mindkét esetben azonos) | a jelszó törlődik, a fókusz a jelszómezőre kerül, azonnal újrapróbálható | [S01 hiba](screenshots/S01_bejelentkezes__error.png), `login-page.component.spec.ts` |
| H2 | Túl sok bejelentkezési kísérlet (429) | „Túl sok bejelentkezési kísérlet. Próbáld újra később.” | a `Retry-After` idő után újra lehet próbálni | `AuthIT.tooManyAttempts…` |
| H3 | A backend nem érhető el (gateway 502/504) | „A szolgáltatás átmenetileg nem érhető el. Próbáld újra később.” | **Újrapróbálás** gomb a hibadobozban | [S03 hiba](screenshots/S03_attekintes__error.png), `other-pages.spec.ts`, `GatewayBackendDownTest` |
| H4 | Nincs hálózat (a böngésző nem éri el a szervert) | „Nem sikerült elérni a szervert. Ellenőrizd a kapcsolatot.” | Frissítés / Újrapróbálás | `error.util.spec.ts` |
| H5 | Hibás űrlapmezők (400/2001) | mezőnként piros keret és magyar magyarázat; a szerver mezőhibái is a mezőhöz kerülnek | javítás után újra beküldhető, a beírt adat megmarad | [S04 űrlaphiba](screenshots/S04_uj_csomag__error.png) |
| H6 | Hibás átvételi kód (400/2004) | „Hibás átvételi kód.” | az ablak nyitva marad, a kód javítható; a csomag állapota nem változik | [S04 átvétel hiba](screenshots/S04_atvetel__error.png), E2E 2. teszt |
| H7 | Az automata a választás óta megtelt (400/2003) | „Az automata megtelt: APM-BP01. Válassz másik automatát.” | az ablak nyitva marad, másik automata választható | [S05 hiba](screenshots/S05_kiszallitas_modal__error.png), `CapacityIT` |
| H8 | Lejárt munkamenet / letiltott fiók (401) | átirányítás a bejelentkezésre, „A munkamenet lejárt” | belépés után vissza az eredeti oldalra | E2E 4. teszt |
| H9 | Lejárt átvételi határidő (400/2007) | „Az átvételi határidő lejárt, a csomag már nem vehető át.”; a csomag „Lejárt” | az operátor visszaküldheti a feladónak | `ParcelExpiryIT` |
| H10 | Üres találat / nincs adat | lásd alább | – | [S04 üres](screenshots/S04_csomagok__empty.png), [S09 üres](screenshots/S09_ertesitesek__empty.png) |

### Edge case-ek

| Helyzet | Kezelés |
|---|---|
| Dupla kattintás a mentésre | a művelet idejére minden műveletgomb tiltott (`busy`), így nem megy el két kérés |
| Ugyanaz a csomagszám kétszer | 409: „Ez a csomagszám már foglalt: PCL-…” – az űrlap nyitva marad, a beírt adatok megmaradnak (`ParcelLifecycleIT…duplicateParcelNumber_is409`) |
| Két operátor egyszerre módosítja ugyanazt a csomagot | optimista zárolás (`@Version`): a második 409/2006-ot kap, „Az adatot időközben más módosította. Frissítsd az oldalt, és próbáld újra.” |
| Két operátor egyszerre tölti az utolsó szabad rekeszt | csak az egyik sikerül, a másik H7-et kap (`CapacityIT`) |
| Ügyfél más ügyfél csomagjának azonosítóját írja az URL-be | 404 – a csomag létezése sem derül ki (`ParcelScopingIT`) |

## Üres állapotok

| Hol | Mit lát | Mit tehet |
|---|---|---|
| Csomaglista, még nincs csomag | „Nincs találat – Még nincs csomag.” | munkatárs: „Új csomag” gomb a fejlécben |
| Csomaglista, a szűrés nem talál | „Nincs a szűrésnek megfelelő csomag.” | „Mind” szűrő / keresés törlése |
| Részletek panel | „Válassz egy csomagot – a listában kiválasztott csomag részletei és műveletei itt jelennek meg.” | – |
| Értesítések | „Nincs értesítés – Az új értesítések itt jelennek meg.” | – |
| Automaták, ügyfelek | „Még nincs automata / ügyfél”, kereséskor „Nincs találat” | admin: „Új automata”, „Új ügyfél” |
| Áttekintés | „Még nincs csomag”, „Nincs aktív automata” a megfelelő kártyán | – |

Betöltés közben üres állapot helyett helykitöltő (skeleton) látszik, a lista `aria-busy` jelzéssel
(`other-pages.spec.ts`), így a felhasználó nem hiszi, hogy nincs adat.

## Akadálymentesség (minimum)

- Kontraszt: a használt szöveg- és gombszínpárok legalább 4,5:1-esek ([design_system.md](design_system.md#színek-és-kontraszt)).
- Billentyűzet: „Ugrás a tartalomra” link; látható fókuszkeret; a modális ablak a fókuszt bent
  tartja, Esc-re zár, bezáráskor a fókusz visszakerül; a mobilmenü Esc-re zár.
- Képernyőolvasó: minden mezőnek címkéje van; hibás mezőn `aria-invalid`, a hibaüzenet `aria-describedby`-jal kötődik a mezőhöz (`parcels-page.component.spec.ts`);
  a hibák `role="alert"`, a visszajelzések `aria-live` régióban jelennek meg; az ikonok `aria-hidden`.
- Mozgás: `prefers-reduced-motion` esetén nincs animáció.
- Ellenőrzés: axe-core minden oldalon és a kiszállítás ablakon (`e2e/app.spec.ts`), ESLint
  template-a11y szabályok (`ng lint`). Valódi képernyőolvasós (NVDA, VoiceOver) próba nem volt; ez ismert hiányosság.

## UX-mérőszámok

A mérőszámok definíciója és lekérdezései: [metrics.md](../01_product/metrics.md#ux-mérőszámok-elvi-instrumentálás-nélkül).
Az F1 tölcsér lépései (rögzítés → kiszállítás → átvétel) az auditnapló `CREATE`, `DELIVER_TO_APM`
és `PICKUP` bejegyzéseiből számolhatók; a H5–H7 hibák aránya a Prometheus 400-as válaszaiból.
