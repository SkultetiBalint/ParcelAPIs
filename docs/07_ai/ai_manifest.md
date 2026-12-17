# AI Manifest

## Használt eszközök

| Eszköz | Verzió / modell | Időszak | Mire |
|---|---|---|---|
| Anthropic Claude | Claude Sonnet | 2026. február–április | tervezési segítség, hibadiagnózis, kisebb kódrészletek, UI design (nyers napló: [ai_log.jsonl](../ai/ai_log.jsonl)) |
| Anthropic Claude | Claude Opus 5.5 | 2026. április-május, november-december | a kód és a dokumentáció átvilágítása a leadási követelmények alapján, CI, a tesztek és a dokumentáció átdolgozása [prompt_log.md](prompt_log.md)|
| Docker Desktop – Gordon | a Docker Desktopba épített AI-asszisztens | 2026. március | Dockerfile készítése, Compose összeállítása


## Felhasználási területek

| Terület | AI szerepe | Emberi szerep |
|---|---|---|
| Tervezés | alternatívák és tradeoffok (ADR-ek), követelmény–hiány elemzés | a szempontok és a végső döntések, a scope |
| Teszt | teszteseteket javasolt és írt az elfogadási kritériumokból | a tesztek futtatása, az eredmény rögzítése |
| Felület (GUI/UX) | komponensek és stílus; az átdolgozásban a felület javítása és a GUI/UX csomag | az interjúk alapján a követelmények, az elfogadás |
| Dokumentáció | a repó dokumentációja | a saját adatok megadása (interjúk, nevek, dátumok), tartalmi ellenőrzés |
| Hibakeresés | hipotézisek a naplók alapján | reprodukálás, naplók megosztása |

## Tiltások – mit nem adtam ki az AI-nak

- Valódi személyes adatot (az interjúk anonimizáltak, a demó adatok kitaláltak).
- Jelszót, tokent, JWT titkot, Hetzner tokent, `.env` tartalmat (a példákban helykitöltők vannak).

## Kritikus döntések (emberi döntések)

1. **A jogosultságot a backend két rétegben ellenőrzi**, URL-szabályokkal a SecurityConfig-ban és @PreAuthorize annotációval. A szerepkört minden kérésnél az adatbázisból tölti be, nem a tokenből, így egy letiltott fiók azonnal kizáródik.
2. **A bejelentkezési korlát IP-címenként működik**, és a továbbított IP-fejlécnek csak belső proxytól hisz.
3. A túlfoglalás ellen **optimista zár (@Version)** és **adatbázis-megszorítások** védenek.
4. A gateway Feign-klienseit egy általános továbbítóra cseréltem

## Kockázatok és kezelésük

| Kockázat | Kezelés |
|---|---|
| Hallucinált API / nem létező könyvtárverzió | a frontend minden függősége telepítve és lefordítva; a backend fordítása a hallgató gépén (`mvnw verify`), a hibák visszacsatolva ([verification_log.md](verification_log.md)) |
| Hibás biztonsági tanács | minden biztonsági állításhoz automata teszt (JWT, jogosultság, IDOR, hibaszivárgás) – [threat_model.md](../05_security_ops/threat_model.md) |
| Licenc | csak engedékeny licencű függőségek, lista: [privacy_licensing.md](../05_security_ops/privacy_licensing.md) |
