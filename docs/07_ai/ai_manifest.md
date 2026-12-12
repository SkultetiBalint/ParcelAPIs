# AI Manifest

## Használt eszközök

| Eszköz | Verzió / modell | Időszak | Mire |
|---|---|---|---|
| Anthropic Claude (chat) | Claude Sonnet | 2026. április–május | tervezési segítség, hibadiagnózis, kisebb kódrészletek (nyers napló: [ai_log.jsonl](../ai/ai_log.jsonl)) |
| GitHub Copilot | IDE-bővítmény | 2026. tavasz | kódkiegészítés ([usage_plan.yaml](../ai/usage_plan.yaml)) |
| Anthropic Claude (Cowork) | Claude Opus 5.5 | 2026. november–december | a kód és a dokumentáció átvilágítása a leadási követelmények alapján, majd a backend, gateway, frontend, infrastruktúra, tesztek és dokumentáció átdolgozása ([prompt_log.md](prompt_log.md) P-11–P-14); a szakdolgozat szövegének átírása a kódhoz igazítva (`ParcelAPI_szakdolgozat_v2.docx`, MI-fejezet nélkül) és a scorecard-tervezet (P-16) |
| Docker Desktop – Gordon | a Docker Desktopba épített AI-asszisztens | 2026. november | a helyi Docker-kapcsolat helyreállítása, `.env` létrehozása, a Dockerfile-ok sorvég-javítása ([prompt_log.md](prompt_log.md) P-15) |

## Felhasználási területek

| Terület | AI szerepe | Emberi szerep |
|---|---|---|
| Tervezés | alternatívák és tradeoffok (ADR-ek), követelmény–hiány elemzés | a szempontok és a végső döntések, a scope |
| Kód | a 2026. novemberi átdolgozás kódjának nagy része AI-generált | átnézés, helyi fordítás és tesztfuttatás (`mvnw verify`), elfogadás vagy javítás |
| Teszt | teszteseteket javasolt és írt az elfogadási kritériumokból | a tesztek futtatása, az eredmény rögzítése |
| Dokumentáció | vázlatok a valós kódból | tartalmi ellenőrzés, a saját adatok (mérések, CI-linkek, pilot) kitöltése |
| Hibakeresés | hipotézisek a naplók alapján | reprodukálás, naplók megosztása |

## Tiltások – mit nem adtunk ki az AI-nak

- Valódi személyes adatot (az interjúk anonimizáltak, a demó adatok kitaláltak).
- Jelszót, tokent, JWT titkot, Hetzner tokent, `.env` tartalmat (a példákban helykitöltők vannak).
- A konzulensi levelek és a dolgozat szövegét csak a követelmények kinyeréséhez, a saját munkakönyvtárban dolgozta fel az eszköz; harmadik félnek nem került továbbításra.

## Kritikus döntések (ember döntött)

1. **Mindkét keretrendszer frissítése** (Spring Boot 3.5, Angular 22) a régi verziókon maradás helyett – a hallgató választása az AI által felkínált lehetőségek közül (2026-11-13).
2. **A módosítások közvetlenül a projektmappába kerülnek**, nem külön ágra/archívumba (2026-11-13).
3. **A dokumentáció a kóddal együtt készüljön**, és ahol csak a hallgató ismeri az adatot, ott jelölés álljon ([IDE KELL ADAT]) – kitalált számok helyett (2026-11-13).
4. **A Java-kód fordítását és tesztjét a hallgató futtatja helyben**, mert az AI környezetéből a Maven Central nem volt elérhető; a kimenet alapján javítunk (2026-11-13).
5. [IDE KELL ADAT: további saját döntések – pl. a demó adatok tartalma, az ADR-ek elfogadása vagy elvetése az átnézés után]

## Kockázatok és kezelésük

| Kockázat | Kezelés |
|---|---|
| Hallucinált API / nem létező könyvtárverzió | a frontend minden függősége telepítve és lefordítva; a backend fordítása a hallgató gépén (`mvnw verify`), a hibák visszacsatolva ([verification_log.md](verification_log.md)) |
| Hibás biztonsági tanács | minden biztonsági állításhoz automata teszt (JWT, jogosultság, IDOR, hibaszivárgás) – [threat_model.md](../05_security_ops/threat_model.md) |
| A dokumentáció olyat állít, ami nincs implementálva | minden állítás mellett bizonyíték (teszt, fájl); ahol nincs, [IDE KELL ADAT] jelölés |
| Licenc | csak engedékeny licencű függőségek, lista: [privacy_licensing.md](../05_security_ops/privacy_licensing.md) |
| Túlzott függés az AI-tól | a hallgató átnézi és a védésen el tudja magyarázni az átdolgozott kódot; a módosítások a git történetben követhetők |
