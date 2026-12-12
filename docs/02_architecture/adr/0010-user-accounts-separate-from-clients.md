# ADR-0010 – Bejelentkezési fiókok külön táblában az ügyfelektől

| Mező | Érték |
|---|---|
| Dátum | 2026-11-13 |
| Státusz | Elfogadva |
| Döntéshozó | Skulteti Bálint |

## Kontextus

Az ügyfél (feladó/címzett) üzleti adat, a bejelentkezési fiók biztonsági adat. Az első változatban a
`clients` tábla `role` mezővel keverte a kettőt, a munkatársaknak „ügyfélként” kellett létezniük, és
a jelszavak nem az adatbázisban voltak.

## Döntés

- Új `app_users` tábla: felhasználónév, BCrypt hash, szerepkör, `enabled`, és CLIENT szerepkörnél
  kötelező, egyedi hivatkozás egy ügyfélre (DB CHECK: CLIENT ⇔ van `client_id`).
- Az ügyfél inaktiválása a hozzá tartozó fiókot is letiltja.
- Élesben nincs demó fiók: az első admin a `APP_BOOTSTRAP_ADMIN_*` változókból jön létre, ha még
  nincs felhasználó (jelszó min. 12 karakter). További fiókokat az admin hoz létre a felületen.
- A csomagok továbbra is az ügyfél **e-mail címére** hivatkoznak (meglévő modell); az e-mail ezért
  nem módosítható (API és felület is tiltja). Az azonosító alapú hivatkozásra váltás a [tech_debt.md](../tech_debt.md) első tétele.

## Alternatívák

1. **Egy tábla (ügyfél = felhasználó)** – kevesebb tábla, de a munkatársak nem ügyfelek, és a
   jogosultság keveredik az üzleti adattal.
2. **Külső identitásszolgáltató** – lásd ADR-0002.
3. **Azonnali átállás azonosító alapú csomag–ügyfél kapcsolatra** – tisztább, de az adatmodell és a
   demó adatok teljes átírását igényelte volna a kiadás előtt.

## Következmények

- \+ A szerepkör és a fiókállapot egy helyen, auditálva változik.
- \+ Az ügyfél-adatszűkítés (`clientId`) egyértelmű.
- − Egy ügyfélhez legfeljebb egy fiók tartozhat (tudatos egyszerűsítés).

## Ellenőrzés

`UserServiceTest` (CLIENT ügyfél nélkül 400, munkatárs ügyféllel 400, foglalt név és foglalt ügyfél
409, saját fiók nem tiltható), `ClientServiceTest.deactivateClient_alsoDisablesLinkedLogin`,
`FlywayMigrationIT.databaseConstraintsProtectInvariants`, `AuthIT.disabledUserCannotLogIn…`.
