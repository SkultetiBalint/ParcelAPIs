# ADR-0006 – PostgreSQL és Flyway migrációk, `ddl-auto=validate`

| Mező | Érték |
|---|---|
| Dátum | 2026-11-13 |
| Státusz | Elfogadva |
| Döntéshozó | Skulteti Bálint |

## Kontextus

Korábban minden induláskor lefutott a `db/schema.sql` (`CREATE TABLE IF NOT EXISTS`) és a `db/data.sql`
(demó adatok, `spring.sql.init.mode=always`), a Hibernate pedig nem ellenőrizte a sémát (`ddl-auto=none`).
Így a séma nem volt verziózott: egy meglévő adatbázison az új oszlop vagy megszorítás csendben elmaradt;
a demó adat minden környezetbe, élesbe is bekerült; és az adatbázis-szintű integritási szabályok
(kapacitás, állapotok) hiányoztak.

## Döntés

- PostgreSQL 16; a séma **kizárólag Flyway migrációkból** jön létre (`db/migration/V1__initial_schema.sql`).
- A Hibernate csak ellenőriz (`ddl-auto=validate`): ha az entitás és a séma eltér, az alkalmazás el sem indul.
- Demó adatok külön helyen (`db/seed/V1000__demo_data.sql`), csak a `demo`, `dev` és `test` profil tölti be.
- Integritás az adatbázisban is: CHECK megszorítások (állapotok, súly 0–50 kg, `0 ≤ current_load ≤ capacity`,
  feladó ≠ címzett, CLIENT fiókhoz ügyfél kötelező), idegen kulcsok, egyedi indexek.
- Párhuzamos módosítás ellen `@Version` optimista zár az `apms` és `parcels` táblán.
- Séma-változás mindig új, előre haladó migrációval (V2, V3 …); a lefutott migrációt nem módosítjuk.

## Alternatívák

1. **Liquibase** – rugalmasabb (XML/YAML, rollback), de a sima SQL olvashatóbb a dolgozatban.
2. **Hibernate `ddl-auto=update`** – kényelmes, de nem verziózott és nem kiszámítható élesben.
3. **Pesszimista zár (`SELECT … FOR UPDATE`)** az automatára – biztos, de sorbaállítja a kéréseket; a ritka ütközéshez az optimista zár elég.

## Következmények

- \+ A séma reprodukálható, verziózott, és a kóddal együtt kerül felülvizsgálatra.
- \+ Hibás alkalmazáskód sem tud érvénytelen adatot írni (második védelmi vonal).
- − Minden entitásváltozáshoz migrációt is kell írni.
- − Ha egy adatbázison a `demo` profil futott (V1000), később `prod` profillal a Flyway validáció
  hibát jelez – élesben mindig üres adatbázissal kell indulni (runbook).

## Ellenőrzés

`FlywayMigrationIT` (minden migráció lefutott, nincs függőben; a CHECK megszorítások elutasítják az
érvénytelen adatot; a demó adatokban a foglaltság egyezik az átvehető csomagok számával),
az összes `*IT` valódi PostgreSQL-en (Testcontainers) fut a migrált sémán.
