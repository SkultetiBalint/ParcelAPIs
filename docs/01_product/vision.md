# Termékvízió – ParcelAPI

## Probléma

Kisebb csomagautomata-hálózatok (városi futárszolgálat, egyetemi kampusz, irodaház) üzemeltetői
ma táblázatokkal és telefonnal követik, melyik csomag hol tart, melyik automata telt meg, és ki nem
vette át a csomagját. Az interjúk ([interviews/](../interviews/)) szerint a leggyakoribb fájdalom: a
megtelt automatába indított csomag (újraszállítás), a lejárt csomagok késői észlelése, és hogy a
címzett nem tudja, mikor és hol veheti át a csomagot. A nagy szolgáltatók (Foxpost, Packeta, MPL)
rendszerei zártak, kis hálózatra nem érhetők el, ezért most éri meg egy egyszerű, önállóan
telepíthető megoldás.

## Célfelhasználók

| Persona | Kik ők | Célok | Frusztrációk |
|---|---|---|---|
| **Bence, operátor** (INT-001) | futárszolgálat diszpécsere, műszakonként 200–400 csomag | gyorsan rögzíteni, a megfelelő automatába küldeni, látni a telítettséget | megtelt automata csak a helyszínen derül ki; kézi lejárat-követés |
| **Anna, magánügyfél** (INT-002) | csomagot kap és ad fel | tudni, hol a csomag, mikor és milyen kóddal veheti át | e-mailben elveszett kód; lejárt határidő miatt visszaküldött csomag |

## Értékajánlat

- A csomag teljes útja egy helyen: rögzítés → szállítás → automatába helyezés → átvétel vagy
  lejárat → visszaküldés, minden lépés nyomkövetéssel és auditnaplóval.
- A rendszer **nem enged megtelt vagy inaktív automatába** kiszállítani, és nem enged szabálytalan
  állapotváltást (állapotgép) – ez közvetlenül az újraszállítást csökkenti.
- A **lejárt csomagokat automatikusan** lejártnak jelöli, felszabadítja a rekeszt, és értesíti a
  feladót és a címzettet.
- Az ügyfél a saját felületén látja a csomagjait és a **biztonságosan generált átvételi kódot** –
  más ügyfél adatához nem fér hozzá.
- Egy paranccsal telepíthető saját szerverre (docker compose), nincs licencdíj vagy vendor lock-in.

## Siker definíciója

Részletesen: [metrics.md](metrics.md).

- **North Star:** határidőn belül átvett csomagok aránya (átvett / automatába került, 7 napos ablak).
- **Guardrail:** kiszállítási kísérletek elutasítási aránya (megtelt/inaktív automata),
  API-hibaarány (5xx), p95 válaszidő.

## Non-goals (ebben a változatban nem)

1. Valódi automata-hardver vezérlése (rekesznyitás) – a rendszer az átvételt kóddal rögzíti.
2. Útvonaltervezés, futár-diszpécselés, járműkövetés.
3. Fizetés, utánvét, számlázás.
4. Valódi e-mail/SMS küldés – az értesítések az alkalmazáson belül jelennek meg (a csatorna mező
   előkészített).
5. Natív mobilalkalmazás – a webes felület reszponzív.
6. Több szervezet (multi-tenant) kiszolgálása egy telepítésből.

## Kockázatok és bizonytalanságok

| Kockázat | Hatás | Mitigáció |
|---|---|---|
| Két operátor egyszerre foglalja az utolsó rekeszt | túlfoglalt automata | optimista zárolás (`@Version`) + DB CHECK (`current_load <= capacity`), lásd [ADR-0006](../02_architecture/adr/0006-postgresql-flyway-migrations.md) |
| Átvételi kód kitalálása | illetéktelen átvétel | 8 karakteres, 32 elemű ábécéből SecureRandom-mal generált kód (~10¹² lehetőség), csak a címzett látja |
| Egyedüli fejlesztő, korlátozott idő | hiányos funkciók | szigorú MVP ([scope_contract.md](scope_contract.md)), non-goals, CI minőségkapuk |
| A valós felhasználók igényei eltérnek az interjúktól | rossz prioritás | 5 interjú; valós felhasználói pilot nem volt, ezért ez a kockázat nyitott marad |
| Kis VM-en kevés memória (2 GB) | lassulás, OOM | JVM `MaxRAMPercentage=75`, healthcheck + restart policy, terheléses mérés ([performance.md](../04_quality/performance.md)) |
