# Adatkezelés és licencek

## Adatkategóriák

| Adat | Személyes? | Hol | Miért kell |
|---|---|---|---|
| Ügyfél neve, címe, telefonszáma, e-mail címe | igen | `clients` | csomag feladása, kézbesítése, értesítés |
| Felhasználónév, szerepkör | igen (azonosító) | `app_users` | bejelentkezés, jogosultság |
| Jelszó | – | csak BCrypt hash (`app_users.password_hash`) | bejelentkezés |
| Csomagadatok (szám, súly, méret, automata, időpontok, átvételi kód) | közvetve (ügyfélhez köthető) | `parcels`, `trackings` | a szolgáltatás lényege |
| Értesítések szövege | közvetve | `notifications` | tájékoztatás |
| Auditnapló (ki, mit, mikor) | igen (felhasználónév) | `audit_logs` | elszámoltathatóság |
| Alkalmazásnapló | nem (csak azonosítók, kérésazonosító, IP nem) | konténer stdout | hibakeresés |
| Böngésző | munkamenet-token, felhasználónév, szerepkör | `sessionStorage` (a fül bezárásával törlődik) | munkamenet |

A demó és tesztadatok mind kitaláltak (fiktív nevek, `example.hu` címek).

## Adatáramlás

Böngésző → (HTTPS) → Caddy → gateway → backend → PostgreSQL, mind ugyanazon a VM-en. Személyes adat
**nem kerül külső szolgáltatáshoz** (nincs analitika, CDN, e-mail-szolgáltató, külső betűkészlet).
A mentések a VM-en maradnak (`/opt/parcelapi/backups`); külső tárolóra másolásuk titkosítva javasolt
(runbook).

## Megőrzés és törlés

Lásd [data_model.md – Adatélettartam](../03_design/data_model.md#adatélettartam). Törlési kérelemnél
(GDPR 17. cikk) az ügyfél adatai anonimizálhatók, a csomagtörténet megtartásával:

```sql
-- Csak adminisztrátor, mentés után, tranzakcióban
BEGIN;
UPDATE clients SET client_name = 'Törölt ügyfél', address = NULL, zipcode = NULL, city = NULL,
       phone = NULL, status = 'INACTIVE' WHERE id = :clientId;
UPDATE app_users SET enabled = FALSE, username = 'torolt-' || id WHERE client_id = :clientId;
COMMIT;
```

Az e-mail cím a csomagok hivatkozása miatt marad; az azonosító alapú hivatkozásra váltás után ez is
anonimizálható ([tech_debt.md](../02_architecture/tech_debt.md)).

## Hozzáférés

| Szerepkör | Mit lát |
|---|---|
| ADMIN | mindent, fiókokat is kezel |
| OPERATOR | minden csomagot, ügyfelet, automatát, értesítést; fiókot nem |
| CLIENT | csak a saját csomagjait (feladó vagy címzett), a neki címzett átvételi kódot és a saját értesítéseit |
| Üzemeltető (SSH) | adatbázis-hozzáférés a VM-en – csak az admin IP-ről, kulccsal |

## AI-használat és adatok

AI-eszköznek nem adtunk át valódi személyes adatot, jelszót vagy titkot; csak kódot, szintetikus
adatot és a projekt dokumentumait ([ai_manifest.md](../07_ai/ai_manifest.md)).

## Harmadik fél komponensek és licencek

| Komponens | Licenc | Megjegyzés |
|---|---|---|
| Spring Boot, Spring Framework, Spring Security, Spring Data | Apache-2.0 | |
| Hibernate ORM | Apache-2.0 (6.x) | |
| Flyway Community | Apache-2.0 | |
| PostgreSQL JDBC, PostgreSQL | BSD-2-Clause / PostgreSQL License | |
| jjwt | Apache-2.0 | |
| MapStruct | Apache-2.0 | |
| Lombok | MIT | csak fordításkor |
| springdoc-openapi | Apache-2.0 | |
| Micrometer | Apache-2.0 | |
| Testcontainers, JUnit 5, Mockito, AssertJ | MIT / EPL-2.0 / MIT / Apache-2.0 | csak tesztben |
| Angular, RxJS | MIT / Apache-2.0 | |
| Tailwind CSS | MIT | |
| Lucide ikonok (`lucide`) | ISC | |
| Inter betűkészlet (`@fontsource/inter`) | SIL Open Font License 1.1 | |
| Vitest, Playwright, axe-core, ESLint | MIT / Apache-2.0 / MPL-2.0 / MIT | csak fejlesztéskor |
| Caddy | Apache-2.0 | |
| Eclipse Temurin (OpenJDK) | GPLv2 + Classpath Exception | futtatókörnyezet |

Mindegyik engedi a szakdolgozati és kereskedelmi felhasználást; a copyleft komponensek (Temurin,
axe-core MPL) módosítás nélkül, külön egységként vannak használva. A frontend build a felhasznált
csomagok licencszövegét a `3rdpartylicenses.txt` fájlba gyűjti.

A projekt saját licence: még nincs nyílt forráskódú licenc (`LICENSE` fájl), így minden jog a szerzőé
(ismert hiányosság; a felhasznált komponensek licencei ennek nem akadályai).
