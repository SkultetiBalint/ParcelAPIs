# Fő felhasználói útvonalak (user flow-k)

A flow-k a [personákból és MVP story-kból](../01_product/scope_contract.md) indulnak. Minden lépés a
valódi felületet írja le; a képernyő-azonosítók a [screens.md](screens.md) szerintiek, az oldalfolyam:
[diagrams/pageflow.png](diagrams/pageflow.png).

## F1 – Operátor: csomag rögzítése és kiszállítása automatába

| | |
|---|---|
| **Cél** | A beérkezett csomag bekerüljön a rendszerbe, és a megfelelő automatába kerülve átvehető legyen. |
| **Persona, story** | logisztikai operátor ([INT-001](../interviews/001-bence-logisztikai-operator.json)); US-2, US-3 |
| **Előfeltételek** | operátori vagy adminisztrátori fiók; a feladó és a címzett aktív ügyfél; van aktív automata szabad hellyel |
| **Siker kritérium** | a csomag „Átvehető” állapotú, az automata foglaltsága eggyel nőtt, a címzett értesítést kapott (benne az átvételi kód és a határidő), a nyomkövetésben és az auditnaplóban megjelent minden lépés |
| **Automata teszt** | `e2e/app.spec.ts` – „operátor: csomag rögzítése, szállítás, kiszállítás automatába és átvétel”; backend: `ParcelLifecycleIT.happyPath…` |

1. **Belépés (S01).** Felhasználónév és jelszó; siker után az Áttekintésre (S03) kerül.
2. **Csomagok oldal (S04).** Bal oldalt a lista kereséssel és állapotszűrővel, jobbra a kiválasztott csomag.
3. **Új csomag.** Az „Új csomag” gomb ablakot nyit: csomagszám, feladó, címzett (aktív ügyfelek
   listájából), cél automata, súly, méret. Hibás mezőnél beküldéskor minden hibás mező piros, a
   mező alatt magyar magyarázat áll ([képernyőkép](screenshots/S04_uj_csomag__error.png)).
4. **Rögzítés.** Siker után a csomag kiválasztva, állapota „Rögzítve”; zöld visszajelzés.
5. **Szállítás.** A „Műveletek” részben csak az állapotgép szerint megengedett lépések látszanak:
   „Úton van”, majd „Telephelyre érkezett”.
6. **Kiszállítás automatába (S05).** Az ablak listájában minden automatánál látszik a foglaltság;
   a teli automata nem választható („tele”) ([képernyőkép](screenshots/S05_kiszallitas_modal.png)).
7. **Visszaigazolás.** Az állapot „Átvehető”, megjelenik a határidő (+3 nap), a nyomkövetés új
   eseménnyel bővül ([képernyőkép](screenshots/S04_csomagok.png)).

## F2 – Címzett ügyfél: értesítéstől az átvételig

| | |
|---|---|
| **Cél** | A címzett megtudja, hogy a csomagja átvehető, és a kóddal átveszi. |
| **Persona, story** | magánügyfél ([INT-002](../interviews/002-anna-magan-ugyfel.json)): „a pickup kód egyetlen helyen, vizuálisan kiemelten”; US-4 |
| **Előfeltételek** | ügyfélfiók, amely a csomag címzettjéhez tartozik; a csomag „Átvehető” állapotú |
| **Siker kritérium** | az ügyfél a kódot egy helyen, kiemelve, az automata címével és a határidővel együtt látja; a helyes kóddal az átvétel sikerül, a feladó értesítést kap |
| **Automata teszt** | `e2e/app.spec.ts` – „ügyfél: csak saját csomagok, átvételi kód lekérése…”; backend: `ParcelScopingIT`, `ParcelLifecycleIT` |

1. **Belépés (S01).** Az ügyfél a saját kezdőoldalára, a „Csomagjaim” nézetbe (S06) kerül; munkatársi oldalt nem lát.
2. **Értesítések (S09).** Olvasatlanul, kiemelve: „A csomagod átvehető” – automata, cím, kód, határidő
   ([képernyőkép](screenshots/S09_ertesitesek.png)). A „Csomag megnyitása” link a csomaghoz visz.
3. **Átvételi kód (S06).** Az „Átvételi kód megjelenítése” gomb után nagy, jól olvasható kód,
   másolás gomb, automata és határidő ([képernyőkép](screenshots/S06_ugyfel_atveteli_kod.png)).
   A kódot csak a címzett kérheti le; a feladó és a csomaglista sosem kapja meg.
4. **Átvétel.** Az automatánál (vagy az „Átvétel az automatánál” gombbal) a kód megadása; kis- és
   nagybetű mindegy.
5. **Visszaigazolás.** Az állapot „Átvéve”, a csomag életciklusa lezárul, a feladó értesítést kap.

## F3 – Adminisztrátor: új ügyfél és bejelentkezési fiók (onboarding)

| | |
|---|---|
| **Cél** | Egy új ügyfél felkerül a rendszerbe, és saját fiókkal be tud lépni. |
| **Persona, story** | IT-vezető / adminisztrátor ([INT-003](../interviews/003-gabor-it-vezeto.json)); US-6 |
| **Előfeltételek** | adminisztrátori fiók |
| **Siker kritérium** | az ügyfél megjelenik a listában, a hozzá kötött CLIENT fiókkal belépve csak a saját csomagjait látja |
| **Automata teszt** | `other-pages.spec.ts` (ügyfelek, felhasználók), `ClientServiceTest`, `UserServiceTest`; jogosultság: `SecurityIT` |

1. **Ügyfelek (S08).** „Új ügyfél”: név, cím, irányítószám, város, telefon, e-mail. Az e-mail egyedi
   (foglalt e-mailnél: „Ezzel az e-mail címmel már van ügyfél.”), később nem módosítható.
2. **Felhasználói fiókok (S10).** „Új fiók”: felhasználónév, jelszó, szerepkör; CLIENT szerepkörnél
   az ügyfél kiválasztása kötelező, és egy ügyfélhez egy fiók tartozhat.
3. **Átadás.** A belépési adatokat az adminisztrátor a szervezet saját csatornáján adja át
   (a rendszer nem küld jelszót e-mailben).
4. **Visszaigazolás.** Zöld visszajelzés; az új ügyfél belépve az F2 1. lépésénél tart.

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
  template-a11y szabályok (`ng lint`). Valódi képernyőolvasós próba: [IDE KELL ADAT: NVDA vagy VoiceOver próba eredménye].

## UX-mérőszámok

A mérőszámok definíciója és lekérdezései: [metrics.md](../01_product/metrics.md#ux-mérőszámok-elvi-instrumentálás-nélkül).
Az F1 tölcsér lépései (rögzítés → kiszállítás → átvétel) az auditnapló `CREATE`, `DELIVER_TO_APM`
és `PICKUP` bejegyzéseiből számolhatók; a H5–H7 hibák aránya a Prometheus 400-as válaszaiból.
