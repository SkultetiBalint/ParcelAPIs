# Technikai adósság és ütemterv

| Tétel | Miért maradt így | Kockázat | Terv |
|---|---|---|---|
| A csomag a feladóra/címzettre e-mail címmel hivatkozik (nem azonosítóval) | a meglévő adatmodell és a demó adatok kompatibilitása; az e-mail nem módosítható, így a hivatkozás stabil | e-mail-cím-csere nem támogatott | v1.1: `sender_id`/`receiver_id` oszlop új Flyway migrációval, átmeneti időszakkal ([ADR-0010](adr/0010-user-accounts-separate-from-clients.md)) |
| Bejelentkezési korlát memóriában | egy példányban fut a backend | több példánynál nem közös a számláló | közös tároló (Redis) vagy a reverse proxy rate limitje, ha több példány fut |
| JWT visszavonása csak fiók-letiltással | rövid (1 órás) token, minden kérésnél DB-ellenőrzés | ellopott token 1 órán át használható, amíg a fiók aktív | refresh token + rövidebb élettartam |
| Az értesítés csak alkalmazáson belüli | non-goal (vision.md) | a címzett nem kap e-mailt | SMTP csatorna a `channel` mező mentén |
| Nincs saját jelszócsere-felület | MVP-ből kimaradt | az admin állít be kezdő jelszót | stretch: „Jelszócsere” oldal + kötelező csere első belépéskor |
| A csomaglista nincs lapozva | a demó és a várható kezdeti adatmennyiségnél nem okoz gondot; a felület kliensoldalon szűr | a mérés szerint ez a leglassabb kérés, és a költsége a csomagok számával nő ([performance.md](../04_quality/performance.md#szűk-keresztmetszet)) | szerveroldali lapozás és szűrés (`page`, `size`, állapot), a felület ehhez igazítva |
| A gateway nem gyorsítótáraz | minden kérés friss adat | magasabb backend-terhelés | csak mérés után, ha a p95 cél sérül |
| Spring Boot 3.5 (a 4.x helyett), Tailwind CSS 3.4 (a 4.x helyett) | az átdolgozáskor a legkisebb kockázatú frissítés a 3.x sorozat utolsó ága volt; a Tailwind 4 konfigurációs modellje eltér | a régebbi ágak biztonsági javításai előbb-utóbb megszűnnek | v1.1: Spring Boot 4.x és Tailwind 4 külön ágon, a teljes tesztkészlettel ellenőrizve |
| A `org.example` csomagnév | a meglévő kód és dokumentáció hivatkozik rá | csak esztétikai | átnevezés egy külön, csak refaktor commitban |

## Ütemterv (következő 3–5 lépés)

1. Azonosító alapú ügyfélhivatkozás a csomagokon (migráció + backfill).
2. E-mail értesítés (SMTP), sablonokkal.
3. Jelszócsere és első belépéskori kötelező csere.
4. Csomagcímke QR-kóddal.
5. Ügyféloldali önkiszolgáló regisztráció e-mail-megerősítéssel.
