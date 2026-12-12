# ADR-0002 – Állapotmentes JWT, adatbázisban tárolt fiókokkal

| Mező | Érték |
|---|---|
| Dátum | 2026-03-18 (módosítva: 2026-11-13) |
| Státusz | Elfogadva |
| Döntéshozó | Skulteti Bálint |

## Kontextus

Három szerepkör van (ADMIN, OPERATOR, CLIENT). Az első változatban a felhasználók a
konfigurációban, beégetett jelszóval voltak, a token a teljes jogosultságot hordozta, így egy
letiltott vagy lefokozott felhasználó a lejáratig mindent megtehetett, és ügyfél-szintű
adatszűkítés sem volt.

## Döntés

- A fiókok az `app_users` táblában vannak, BCrypt jelszó-hash-sel ([ADR-0010](0010-user-accounts-separate-from-clients.md)).
- Bejelentkezéskor HS256-tal aláírt, 1 órás JWT (`sub` = felhasználónév, `role`), a titok legalább
  32 bájt, csak környezeti változóból (`SECURITY_JWT_SECRET`).
- **Minden kérésnél** a felhasználó az adatbázisból töltődik be: a jogosultság az aktuális
  szerepkör, letiltott fiók tokenje azonnal érvénytelen.
- Jogosultság két rétegben: URL-szabályok (`SecurityConfig`) és `@PreAuthorize`; ügyfélnél az adatok
  szűkítése a service-ben (idegen rekord: 404).
- Bejelentkezési korlát IP-címenként (alapértelmezés 10/perc, 429 + `Retry-After`); ismeretlen
  felhasználónál is lefut egy BCrypt-ellenőrzés, így a válaszidő nem árulja el, létezik-e a fiók.
- A felület a tokent `sessionStorage`-ban tartja (a fül bezárásával megszűnik), lejáratkor és 401-nél kiléptet.

## Alternatívák

1. **Szerveroldali munkamenet (cookie)** – egyszerű visszavonás, de CSRF-védelem és munkamenet-tárolás
   kell; a gateway mögött a cookie-kezelés külön figyelmet igényel.
2. **OAuth2/OIDC (Keycloak)** – ipari szabvány, de egy plusz, üzemeltetendő szolgáltatás egy
   háromszerepkörös belső rendszerhez; a szakdolgozat keretein túlmutat.
3. **JWT a szerepkörrel, DB-ellenőrzés nélkül** – gyorsabb, de letiltás/lefokozás csak a lejárat után érvényes.

## Következmények

- \+ Letiltás és szerepkör-változás azonnal érvényes; a token kis értékű, ha ellopják.
- \+ A backend állapotmentes marad (a korlát számlálóját kivéve).
- − Kérésenként egy egyszerű, indexelt lekérdezés az `app_users` táblára.
- − Nincs refresh token: lejáratkor újra be kell jelentkezni (tech_debt.md).
- − `sessionStorage` XSS ellen nem véd; ezt a CSP és az Angular sablon-escapelése csökkenti.

## Ellenőrzés

`JwtServiceTest` (lejárt, idegen kulccsal aláírt, módosított tartalmú és aláírás nélküli token
elutasítása; rövid titok indításkor hiba), `AuthIT` (letiltott fiók tokenje 401, 429), `SecurityIT`
(27 szerepkör–végpont pár), `ParcelScopingIT` (idegen adat 404), `http.interceptors.spec.ts`.
