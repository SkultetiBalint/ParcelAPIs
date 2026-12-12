# Metrikák és mérési terv

## North Star

**Határidőn belül átvett csomagok aránya** = a 7 napos időablakban `PICKED_UP` állapotba került
csomagok / az ugyanebben az ablakban automatába került csomagok.

Miért ez: a rendszer értéke a címzettnek az, hogy időben megkapja a csomagot, az üzemeltetőnek pedig
az, hogy nincs újraszállítás és felesleges rekeszfoglalás.

**Mérés:** az `audit_logs` táblából (`DELIVER_TO_APM`, `PICKUP`, `EXPIRE` akciók):

```sql
SELECT
  count(*) FILTER (WHERE action = 'PICKUP')         AS atvett,
  count(*) FILTER (WHERE action = 'EXPIRE')         AS lejart,
  count(*) FILTER (WHERE action = 'DELIVER_TO_APM') AS automataba
FROM audit_logs
WHERE entity_type = 'PARCEL' AND created_at >= now() - interval '7 days';
```

Célérték a pilotban: ≥ 90%. Aktuális érték nincs: a rendszer nem volt éles használatban, a demó
adatokon pedig a mutató nem értelmezhető (szintetikus adat). Ez ismert hiányosság; a lekérdezés a
pilot első hetétől futtatható.

## Guardrail metrikák

| Metrika | Definíció | Célérték | Mérés |
|---|---|---|---|
| Elutasított kiszállítások aránya | 2003-as (automata megtelt) hibák / kiszállítási kérések | < 2% | Prometheus `http_server_requests_seconds_count{uri="/api/v1/parcels/{id}/deliver-to-apm",status="400"}` és a napló |
| API hibaarány | 5xx válaszok / összes válasz (5 perces ablak) | < 1% | `http_server_requests_seconds_count{status=~"5.."}` |
| p95 válaszidő | a 95. percentilis válaszidő a csomaglistára | < 300 ms (CPX11 VM, 50 párhuzamos felhasználó) | Prometheus hisztogram / [performance.md](../04_quality/performance.md) |

## UX-mérőszámok (elvi, instrumentálás nélkül)

| Lépés | Mérőszám | Hogyan mérném |
|---|---|---|
| Rögzítés → kiszállítás | átlagos idő a `CREATE` és a `DELIVER_TO_APM` audit között | audit-időbélyegek különbsége |
| Átvételi kód megtekintése → átvétel | a kódot megnéző ügyfelek közül hányan vették át | `pickup-code` lekérések (napló) vs. `PICKUP` audit |
| Sikertelen űrlapbeküldések | 400-as válaszok aránya a POST/PUT kérésekben | Prometheus `status="400"` |
