# AI Manifest

## Használt eszközök

| Eszköz | Verzió / modell | Időszak | Mire |
|---|---|---|---|
| Anthropic Claude (chat) | Claude Sonnet | 2026. április–május | tervezési segítség, hibadiagnózis, kisebb kódrészletek (nyers napló: [ai_log.jsonl](../ai/ai_log.jsonl)) |
| GitHub Copilot | IDE-bővítmény | 2026. tavasz | kódkiegészítés ([usage_plan.yaml](../ai/usage_plan.yaml)) |
| Anthropic Claude (Cowork) | Claude Opus 5.5 | 2026. november–december | a kód és a dokumentáció átvilágítása a leadási követelmények alapján, majd a backend, a gateway, a felület, az infrastruktúra, a CI, a tesztek és a dokumentáció átdolgozása ([prompt_log.md](prompt_log.md) P-11–P-14, P-17–P-19); a szakdolgozat szövegének átírása az első változat és a kód alapján, majd rövidítése és nyelvi javítása (P-16, P-20); a GUI/UX csomag (P-20); a scorecard-tervezet (P-16) |
| Docker Desktop – Gordon | a Docker Desktopba épített AI-asszisztens | 2026. november | a helyi Docker-kapcsolat helyreállítása, `.env` létrehozása, a Dockerfile-ok sorvég-javítása ([prompt_log.md](prompt_log.md) P-15) |

Az MI-használat eredeti terve: [usage_plan.yaml](../ai/usage_plan.yaml) (2026. május 3.). A tényleges használat a novemberi–decemberi átdolgozás során eltért a tervtől; ezt ez a manifest, a [prompt_log.md](prompt_log.md) és a [verification_log.md](verification_log.md) rögzíti.

## Felhasználási területek

| Terület | AI szerepe | Emberi szerep |
|---|---|---|
| Tervezés | alternatívák és tradeoffok (ADR-ek), követelmény–hiány elemzés | a szempontok és a végső döntések, a scope |
| Kód | a 2026. novemberi átdolgozás kódjának nagy része AI-generált | átnézés, helyi fordítás és tesztfuttatás (`mvnw verify`), elfogadás vagy javítás |
| Teszt | teszteseteket javasolt és írt az elfogadási kritériumokból | a tesztek futtatása, az eredmény rögzítése |
| Felület (GUI/UX) | tavasszal komponensek és stílus; az átdolgozásban a felület javítása és a GUI/UX csomag (képernyőképek, oldalfolyam, felhasználói útvonalak) | az interjúk alapján a követelmények, az elfogadás |
| Dokumentáció | a repó dokumentációja és a dolgozat 2. változatának szövege a valós kódból (a dolgozat az első változatom alapján) | a saját adatok megadása (interjúk, nevek, dátumok), tartalmi ellenőrzés; a dolgozatban a motiváció, a feladatkiírás és az MI-fejezet |
| Hibakeresés | hipotézisek a naplók alapján | reprodukálás, naplók megosztása |

## Tiltások – mit nem adtam ki az AI-nak

- Valódi személyes adatot (az interjúk anonimizáltak, a demó adatok kitaláltak).
- Jelszót, tokent, JWT titkot, Hetzner tokent, `.env` tartalmat (a példákban helykitöltők vannak).
- A követelmények kinyeréséhez az eszköz a kurzus nyilvános leadási követelményeit, egy általam összeállított teendőlistát és a dolgozat szövegét dolgozta fel, a saját munkakönyvtárában; harmadik félnek nem került továbbításra.

## Kritikus döntések (ember döntött)

1. **Mindkét keretrendszer frissítése** (Spring Boot 3.5, Angular 22) a régi verziókon maradás helyett – a hallgató választása az AI által felkínált lehetőségek közül (2026-11-13).
2. **A módosítások közvetlenül a projektmappába kerülnek**, nem külön ágra/archívumba (2026-11-13).
3. **A dokumentáció a kóddal együtt készüljön**, és ahol csak a hallgató ismeri az adatot, ott jelölés álljon – kitalált számok helyett (2026-11-13).
4. **A Java-kód fordítását és tesztjét a hallgató futtatja helyben**, mert az AI környezetéből a Maven Central nem volt elérhető; a kimenet alapján készül a javítás (2026-11-13).

## Kockázatok és kezelésük

| Kockázat | Kezelés |
|---|---|
| Hallucinált API / nem létező könyvtárverzió | a frontend minden függősége telepítve és lefordítva; a backend fordítása a hallgató gépén (`mvnw verify`), a hibák visszacsatolva ([verification_log.md](verification_log.md)) |
| Hibás biztonsági tanács | minden biztonsági állításhoz automata teszt (JWT, jogosultság, IDOR, hibaszivárgás) – [threat_model.md](../05_security_ops/threat_model.md) |
| A dokumentáció olyat állít, ami nincs implementálva | minden állítás mellett bizonyíték (teszt, fájl, CI-futás); ami nem készült el, az „Ismert hiányosságok” alatt szerepel |
| Licenc | csak engedékeny licencű függőségek, lista: [privacy_licensing.md](../05_security_ops/privacy_licensing.md) |
| Túlzott függés az AI-tól | a hallgató átnézi és a védésen el tudja magyarázni az átdolgozott kódot; a módosítások a git történetben követhetők |
