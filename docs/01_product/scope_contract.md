# Scope Contract – ParcelAPI v1.0

Ez a dokumentum rögzíti, mi tartozik az értékelt kiadásba. Minden MVP story elfogadási
kritériumához automata teszt tartozik (utolsó oszlop). A tesztfájlok útvonala a repó gyökeréhez
képest értendő.

## MVP user story-k

### US-1 Bejelentkezés és szerepkör szerinti hozzáférés
Mint felhasználó, be szeretnék jelentkezni, hogy csak a szerepkörömnek megfelelő funkciókat érjem el.

| # | Elfogadási kritérium (Given–When–Then) | Teszt |
|---|---|---|
| 1.1 | Adott érvényes fiók → bejelentkezéskor JWT-t, lejárati időt és szerepkört kapok, a felület a szerepkör kezdőoldalára visz | `ParcelAPI/.../it/AuthIT.java` (successfulLogin…), `ParcelFrontend/e2e/app.spec.ts` (1. teszt) |
| 1.2 | Hibás jelszó vagy ismeretlen felhasználó → 401, azonos üzenet („Hibás felhasználónév vagy jelszó”) | `AuthIT.wrongPassword_andUnknownUser_getTheSameAnswer`, `AuthServiceTest` |
| 1.3 | Túl sok bejelentkezési kísérlet ugyanarról az IP-ről (alapértelmezés: 10 / perc, `LOGIN_RATE_LIMIT_*`; a tesztprofilban 5) → 429 + `Retry-After` | `AuthIT.tooManyAttempts_is429WithRetryAfter`, `LoginRateLimiterTest` |
| 1.4 | Ügyfél nem éri el a munkatársi funkciókat (403), letiltott fiók tokenje azonnal érvénytelen (401) | `SecurityIT` (27 eset), `AuthIT.disabledUserCannotLogIn…`, `app-shell.component.spec.ts` |
| 1.5 | Lejárt munkamenetnél a felület a bejelentkezésre visz, és jelzi az okát | `e2e/app.spec.ts` (munkamenet-teszt), `auth.service.spec.ts` |

### US-2 Csomag rögzítése és szállítási állapota
Mint operátor, rögzíteni szeretném a csomagot, és követni a szállítását.

| # | Elfogadási kritérium | Teszt |
|---|---|---|
| 2.1 | Érvényes adatokkal (aktív feladó és címzett, aktív automata) → 201, állapot `REGISTERED`, nyomkövetés + értesítés + audit | `ParcelServiceTest.CreateParcel`, `ParcelLifecycleIT`, `e2e/app.spec.ts` |
| 2.2 | Hibás mezők → 400, mezőnkénti magyar hibaüzenet; foglalt csomagszám → 409 | `ParcelLifecycleIT.createValidation…`, `…duplicateParcelNumber_is409` |
| 2.3 | Csak az állapotgép szerinti átmenet engedett (pl. `AT_DEPOT → IN_TRANSIT` → 400, kód 2002) | `ParcelStatusEnumTest` (18 eset), `ParcelLifecycleIT.invalidTransitions…`, `parcels-page.component.spec.ts` |

### US-3 Kiszállítás automatába
Mint operátor, a csomagot egy automatába szeretném helyezni úgy, hogy a címzett átvehesse.

| # | Elfogadási kritérium | Teszt |
|---|---|---|
| 3.1 | Szabad rekesznél → `READY_FOR_PICKUP`, foglaltság +1, 8 karakteres kód, határidő = most + 3 nap | `ParcelServiceTest.DeliverToApm`, `ParcelLifecycleIT.happyPath…` |
| 3.2 | Megtelt automatánál → 400 (kód 2003), semmi nem változik | `CapacityIT.fullApmRejectsDelivery`, `ParcelServiceTest.fullApmRejected` |
| 3.3 | Inaktív automata nem választható; csomagot tartalmazó automata nem inaktiválható | `CapacityIT` |

### US-4 Átvétel kóddal
Mint címzett, a kapott kóddal át szeretném venni a csomagot.

| # | Elfogadási kritérium | Teszt |
|---|---|---|
| 4.1 | Csak a címzett ügyfél kérheti le a kódot; a csomaglista soha nem tartalmazza | `ParcelScopingIT.senderSeesParcelButNotThePickupCode`, `ParcelServiceTest.PickupCode` |
| 4.2 | Helyes kóddal (kis-/nagybetű mindegy) → `PICKED_UP`, rekesz felszabadul, feladó értesítést kap | `ParcelLifecycleIT.happyPath…`, `ParcelServiceTest.Pickup` |
| 4.3 | Hibás kóddal → 400 (2004), semmi nem változik; más ügyfél → 404 akkor is, ha a kód helyes | `ParcelLifecycleIT.wrongPickupCode…`, `ParcelScopingIT.foreignClientCannotPickUp…` |

### US-5 Lejárat és visszaküldés
Mint operátor, azt szeretném, hogy a határidőn túl át nem vett csomag automatikusan lejárjon.

| # | Elfogadási kritérium | Teszt |
|---|---|---|
| 5.1 | Határidő után az ütemezett feladat `EXPIRED`-re állítja, felszabadítja a rekeszt, mindkét félnek értesítést küld | `ParcelExpiryServiceTest`, `ParcelExpiryIT.scheduledExpiry…` |
| 5.2 | Lejárt csomag átvételi kísérlete → 400 (2007), a lejárat mentődik | `ParcelExpiryIT.pickupAfterDeadline…` |
| 5.3 | Lejárt csomag visszaküldhető a feladónak (`RETURNED`) | `ParcelExpiryIT`, `ParcelServiceTest.ReturnUpdateDelete` |

### US-6 Áttekintés és nyilvántartás
Mint adminisztrátor/operátor, egy képernyőn szeretném látni a forgalmat és a hálózat állapotát,
és kezelni az ügyfeleket, automatákat, fiókokat.

| # | Elfogadási kritérium | Teszt |
|---|---|---|
| 6.1 | Dashboard: számlálók, 14 napos forgalom, állapot-megoszlás, legjobban kihasznált automaták | `DashboardServiceTest`, `other-pages.spec.ts` |
| 6.2 | Ügyfél felvétele (e-mail egyedi, később nem módosítható), inaktiválás a fiókot is letiltja | `ClientServiceTest`, `other-pages.spec.ts` |
| 6.3 | Fiókok (csak ADMIN): CLIENT fiókhoz ügyfél kötelező, saját fiók nem tiltható le | `UserServiceTest`, `other-pages.spec.ts` |

## Stretch (ha marad idő)

1. Valódi e-mail értesítés (SMTP) a meglévő `channel` mező mentén.
2. Csomag-címke (QR-kód) nyomtatása.
3. Exportálás CSV-be a dashboardról.
4. Jelszócsere a felhasználó saját oldalán.

## Korlátok

- **Idő:** egy fejlesztő, egy félév; a nem MVP funkciók a non-goals között vannak ([vision.md](vision.md)).
- **Adat:** csak szintetikus demó adatok (fiktív nevek, `example.hu` címek).
- **Platform:** asztali és mobil böngésző; natív alkalmazás nincs.
- **Külső API:** nincs futásidejű külső függőség (a TLS-tanúsítványon kívül), így külső kiesés nem
  érinti a működést.

## Kész definíciója (a kiadásra)

- Minden fenti elfogadási kritériumhoz zöld automata teszt a CI-ban (backend, frontend, rendszerteszt).
- Lint hibamentes (Checkstyle, ESLint), lefedettségi küszöbök teljesülnek (backend 70%, gateway 80%, frontend 70%).
- `docker compose up` után a README szerinti füstteszt hibátlan; Trivy nem talál kritikus/magas, javítható sérülékenységet.
- Titok nincs a repóban; a dokumentáció a kóddal egyezik; a CHANGELOG és a kiadási tag elkészült.
