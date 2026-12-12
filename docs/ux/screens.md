# Képernyőleltár (S01–S10)

Minden képernyő a `ParcelFrontend/src/app/pages` alatt van, lustán betöltött (lazy) útvonalként.
A szerepkör-szűrés a felületen csak kényelmi: a jogosultságot minden kérésnél a backend ellenőrzi
([api.md](../03_design/api.md), `SecurityIT`).

Állapotjelölések: **B** betöltés, **Ü** üres, **H** hiba, **S** siker. Az akadálymentességi oszlop
azt mutatja, mit ellenőriz automatikusan az axe-core (WCAG 2.1 A/AA szabályok, „serious” és
„critical” szint) az `e2e/app.spec.ts`-ben.

| ID | Képernyő | Útvonal | Szerepkör | Állapotok | Képernyőkép | Teszt | Axe |
|---|---|---|---|---|---|---|---|
| S01 | Bejelentkezés | `/login` | vendég | B: gomb „Belépés…”, tiltva · H: hibás jelszó, 429, hálózati hiba (piros doboz, a jelszó törlődik, fókusz a jelszómezőn) · lejárt munkamenet: tájékoztató sáv | [normál](screenshots/S01_bejelentkezes.png), [hiba](screenshots/S01_bejelentkezes__error.png) | `login-page.component.spec.ts`, E2E 1. teszt | ✓ |
| S02 | Alkalmazáskeret | minden belső oldal | mind | szerepkör szerinti menü; 1024 px alatt hamburger menü, háttérre kattintva / Esc-re zár; „Ugrás a tartalomra” link | [mobil](screenshots/S02_mobil_nezet.png) | `app-shell.component.spec.ts` | ✓ (oldalanként) |
| S03 | Áttekintés | `/dashboard` | ADMIN, OPERATOR | B: kártya-helykitöltők · Ü: „Még nincs csomag”, „Nincs aktív automata” · H: hibadoboz **Újrapróbálás** gombbal | [normál](screenshots/S03_attekintes.png), [hiba](screenshots/S03_attekintes__error.png) | `other-pages.spec.ts` (dashboard) | ✓ |
| S04 | Csomagkezelés | `/parcels?select=id` | ADMIN, OPERATOR | B: lista-helykitöltő · Ü: „Még nincs csomag.” / „Nincs a szűrésnek megfelelő csomag.” · H: toast + mezőszintű hibák az űrlapon (a szerver `fieldErrors` mezői is a mezőhöz kerülnek) · S: toast, a részletek frissülnek | [normál](screenshots/S04_csomagok.png), [üres](screenshots/S04_csomagok__empty.png), [űrlaphiba](screenshots/S04_uj_csomag__error.png), [hibás kód](screenshots/S04_atvetel__error.png) | `parcels-page.component.spec.ts`, E2E 2. teszt | ✓ |
| S05 | Kiszállítás automatába (modális) | S04-ből | ADMIN, OPERATOR | a teli automata nem választható („tele”) · H: ha közben megtelt, 400/2003 üzenet, az ablak nyitva marad · S: „Átvehető”, határidő +3 nap | [normál](screenshots/S05_kiszallitas_modal.png), [megtelt](screenshots/S05_kiszallitas_modal__error.png) | `CapacityIT`, E2E 2. teszt | ✓ |
| S06 | Csomagjaim + átvételi kód | `/parcels` | CLIENT | csak saját csomagok; a kód gombnyomásra, kiemelve, másolható, automatával és határidővel · feladóként nincs kód | [normál](screenshots/S06_ugyfel_atveteli_kod.png) | `ParcelScopingIT`, E2E 3. teszt | ✓ |
| S07 | Automaták | `/apms` | ADMIN (módosít), OPERATOR (olvas) | B: kártya-helykitöltők · Ü: „Még nincs automata” / „Nincs találat” · kihasználtsági sáv, „közel telített” ≥ 80% · csomagot tartalmazó automata nem inaktiválható | [normál](screenshots/S07_automatak.png) | `other-pages.spec.ts` (automaták), `CapacityIT` | ✓ |
| S08 | Ügyfelek | `/clients` | ADMIN, OPERATOR | B, Ü, H mint S07 · szerkesztésnél az e-mail nem módosítható · inaktiválás a fiókot is letiltja (megerősítő ablak) | [normál](screenshots/S08_ugyfelek.png) | `other-pages.spec.ts` (ügyfelek), `ClientServiceTest` | ✓ |
| S09 | Értesítések | `/notifications` | mind (munkatárs ügyfelet választ) | B: helykitöltő · Ü: „Nincs értesítés” · H: hibadoboz **Újrapróbálás** gombbal · szűrés: mind / olvasatlan / olvasott | [normál](screenshots/S09_ertesitesek.png), [üres](screenshots/S09_ertesitesek__empty.png) | `other-pages.spec.ts` (értesítések) | ✓ |
| S10 | Felhasználói fiókok | `/users` | ADMIN | B: sor-helykitöltők · CLIENT fiókhoz ügyfél kötelező · a saját fiók nem tiltható le | [normál](screenshots/S10_felhasznalok.png) | `other-pages.spec.ts` (felhasználók), `UserServiceTest` | ✓ |

## Közös viselkedés

| Helyzet | Mit lát a felhasználó | Hol van megvalósítva |
|---|---|---|
| Lejárt vagy visszavont token (401) | átirányítás a bejelentkezésre, „A munkamenet lejárt” sáv, belépés után vissza az eredeti oldalra | `http.interceptors.ts`, `auth.service.ts`; E2E 4. teszt |
| Jogosulatlan oldal (pl. ügyfél → `/dashboard`) | átirányítás a szerepkör kezdőoldalára | `auth.guards.ts`; E2E 3. teszt |
| Hálózati hiba (0) | „Nem sikerült elérni a szervert. Ellenőrizd a kapcsolatot.” | `shared/error.util.ts` |
| Backend nem érhető el (gateway 502/504) | „A szolgáltatás átmenetileg nem érhető el. Próbáld újra később.” | gateway `GatewayExceptionHandler`, `error.util.ts` |
| Párhuzamos módosítás (409/2006) | „Az adatot időközben más módosította. Frissítsd az oldalt, és próbáld újra.” | backend `GlobalExceptionHandler` (`@Version`) |
| Váratlan hiba (500) | „Váratlan hiba történt. Ha a hiba ismétlődik, jelezd a kérésazonosítóval együtt.” – stack trace soha | `GlobalExceptionHandler`, `GlobalExceptionHandlerTest` |
| Siker | zöld toast 4,5 mp-ig (bezárható), a lista és a részletek frissülnek | `toast.service.ts` |
