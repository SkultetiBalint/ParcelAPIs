# Adatmodell

Forrás: [`V1__initial_schema.sql`](../../ParcelAPI/src/main/resources/db/migration/V1__initial_schema.sql)
(ez az igazság forrása; a JPA entitások csak ellenőrzik: `ddl-auto=validate`).

```mermaid
erDiagram
    clients ||--o| app_users : "CLIENT fiók (0..1)"
    clients ||--o{ parcels : "feladó (sender_email)"
    clients ||--o{ parcels : "címzett (receiver_email)"
    apms ||--o{ parcels : "cél automata"
    parcels ||--o{ trackings : "nyomkövetés"
    apms |o--o{ trackings : "hely (opcionális)"
    clients ||--o{ notifications : "kinek"
    parcels |o--o{ notifications : "miről"
```

## Entitások

| Tábla | Cél | Kulcs mezők | Invariánsok (DB szinten) |
|---|---|---|---|
| `clients` | feladók és címzettek | `id`, `email` (egyedi, nem módosítható), `status` | `status ∈ {ACTIVE, INACTIVE}` |
| `app_users` | bejelentkezési fiókok | `id`, `username` (egyedi), `password_hash` (BCrypt), `role`, `client_id` (egyedi), `enabled` | `role ∈ {ADMIN, OPERATOR, CLIENT}`; CLIENT ⇔ van `client_id` |
| `apms` | csomagautomaták | `id`, `apm_code` (egyedi), `capacity`, `current_load`, `active`, `version` | `capacity > 0`; `0 ≤ current_load ≤ capacity` |
| `parcels` | csomagok | `id`, `parcel_number` (egyedi), `sender_email`, `receiver_email`, `target_apm_id`, `current_status`, `pickup_code`, `pickup_deadline`, `deleted`, `version` | állapot a 7 megengedett érték egyike; `0 < weight ≤ 50`; `sender_email ≠ receiver_email` |
| `trackings` | a csomag eseményei (csak hozzáfűzés) | `parcel_id`, `event_type`, `created_by`, `event_date` | az alkalmazás nem módosít és nem töröl (`updatable=false`) |
| `notifications` | alkalmazáson belüli értesítések | `client_id`, `parcel_id`, `type`, `channel`, `is_read` | – |
| `audit_logs` | ki, mit, mikor (csak hozzáfűzés) | `entity_type`, `entity_id`, `action`, `performed_by` | – |
| `flyway_schema_history` | lefutott migrációk (Flyway kezeli) | `version`, `checksum` | – |

További üzleti invariánsok (alkalmazás szinten, tesztekkel):

- `current_load` = az automatában lévő `READY_FOR_PICKUP` csomagok száma (`FlywayMigrationIT.seedDataIsConsistent…`).
- Csomag csak aktív ügyfelek között és aktív automatába rögzíthető.
- Az állapotváltás csak az állapotgép szerint történhet ([ADR-0008](../02_architecture/adr/0008-parcel-state-machine-and-expiry.md)).
- `pickup_code` és `pickup_deadline` csak `READY_FOR_PICKUP`-tól van kitöltve.

## Kapcsolatok és integritás

- Minden kapcsolat idegen kulccsal védett; **nincs kaszkád törlés**: üzleti rekordot a rendszer nem töröl
  fizikailag (ügyfél: `INACTIVE`, csomag: `deleted = true`, fiók: `enabled = false`), így a
  nyomkövetés és az audit teljes marad.
- A csomag az ügyfél e-mail címére hivatkozik (egyedi, nem módosítható); az azonosító alapú
  hivatkozásra váltás tervezett ([tech_debt.md](../02_architecture/tech_debt.md)).
- Párhuzamos módosítás: `version` oszlop (JPA `@Version`) az `apms` és `parcels` táblán; ütközéskor 409 (2006).

## Indexek

| Index | Mire |
|---|---|
| `ix_parcels_ready_deadline` (részleges: `READY_FOR_PICKUP`, nem törölt) | az ütemezett lejárat lekérdezése |
| `ix_parcels_status` (részleges: nem törölt) | dashboard-számlálók |
| `ix_parcels_sender`, `ix_parcels_receiver` | ügyfél saját csomagjai |
| `ix_parcels_target_apm` | egy automata csomagjai (kapacitás, inaktiválás) |
| `ix_parcels_created_at` | 14 napos forgalom, legutóbbi csomagok |
| `ix_trackings_parcel (parcel_id, event_date)` | nyomkövetés időrendben |
| `ix_notifications_client (client_id, created_at DESC)` | értesítéslista |
| `ix_audit_logs_entity (entity_type, entity_id, created_at DESC)` | auditnapló entitásonként |

## Migráció és verziózás

- Minden sémaváltozás új, sorszámozott Flyway-fájl (`V2__…sql`); a már lefutott fájlt tilos módosítani
  (a Flyway checksummal ellenőrzi).
- A migrációk az alkalmazás indulásakor futnak le, mielőtt a kérések kiszolgálása elkezdődik.
- Demó adat: `db/seed/V1000__demo_data.sql`, csak `demo`, `dev`, `test` profilban.
- Futtatás és ellenőrzés: `docker compose up` (a backend naplójában: `Successfully applied 2 migrations`),
  illetve `FlywayMigrationIT`. Kiinduló állapotból vissza nem lehet „lefelé” migrálni; visszaállítás
  mentésből ([deploy_runbook.md](../05_security_ops/deploy_runbook.md)).

## Adatélettartam

| Adat | Megőrzés | Törlés |
|---|---|---|
| Ügyféladatok | amíg az ügyfél aktív; inaktiválás után a csomagtörténet miatt megmarad | kérésre anonimizálás ([privacy_licensing.md](../05_security_ops/privacy_licensing.md)) |
| Fiókok | amíg szükséges | letiltás; anonimizálás kérésre |
| Csomagok, nyomkövetés, audit | 2 év (könyvelési és panaszkezelési célból) – a törlés jelenleg kézi | tervezett ütemezett feladat (tech_debt) |
| Értesítések | 1 év | kézi |
| Mentések | 14 nap | `backup-db.sh` automatikusan |
| Naplók | Docker naplóforgatás: konténerenként legfeljebb 30 MB | automatikus |
