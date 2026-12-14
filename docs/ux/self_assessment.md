# Önértékelés – GUI / UX

Pontozás 1–5 skálán (5 a legjobb), szempontonként egymondatos indoklással. A bizonyítékok a
[képernyőleltárban](screens.md), a [journey-kben](journeys.md) és a [design rendszerben](design_system.md) vannak.

| Szempont | Pontszám | Indoklás |
|---|---|---|
| Vizuális konzisztencia (szín, tipográfia, spacing) | 5 | Minden képernyő ugyanazokat a tokeneket és komponensosztályokat használja, egyedi színkód és eltérő gombstílus nincs. |
| Információs hierarchia és olvashatóság | 4 | Oldalcím, kártyák és a kéthasábos csomagnézet jól tagol, de a csomag részletei sok adatot mutatnak egyszerre. |
| Visszajelzések (loading, validáció, hiba, siker) | 5 | Betöltéskor helykitöltő, beküldéskor mezőszintű validáció, siker után toast, betöltési hibánál hibadoboz „Újrapróbálás” gombbal. |
| Hibakezelés és üres állapotok | 5 | Tíz tipikus hibahelyzet és minden lista üres állapota kezelve, magyar, teendőt is mondó üzenettel, technikai részlet nélkül. |
| Mobil / asztal lefedettség | 4 | Minden képernyő használható 390 px szélességen is, de mobilon a csomagnézet (lista és részletek egymás alatt) hosszú görgetést kér. |
| Akadálymentesség (a11y) | 4 | Az axe-core minden oldalon hiba nélkül fut, a kezelés billentyűzettel teljes, a kontraszt legalább 4,5:1, de valódi képernyőolvasós próba nem volt. |
| Onboarding és új-user élmény | 3 | A mezők alatti formátumleírások és az üres állapotok szövegei vezetnek, de bevezető súgó és saját jelszócsere nincs. |
| Teljesítményérzet (gyorsaság, animációk) | 4 | Az oldalak lustán töltődnek be, a kezdőcsomag 360 kB, a mért API-válaszidő p95-e 12 ms alatti, az animációk rövidek, és `prefers-reduced-motion` esetén kimaradnak. |

**Mire vagyok büszke?** Az átvételi kód megjelenítésére: a címzett egy helyen, kiemelve, az automata
címével és a határidővel együtt látja, és egy gombbal ki is másolhatja – ezt az ügyfélinterjú kérte.
Arra is, hogy a megtelt automata már a kiválasztáskor sem választható, és ha közben telik meg, az
ablak nyitva marad, és érthető üzenet mondja meg, mi a teendő.

**Mit fejlesztenék tovább, ha lenne még két hét?** Mobilon a csomagnézetet lépésenként (lista, majd
részletek) jeleníteném meg, hogy ne kelljen hosszan görgetni. Bevezető súgót és saját jelszócserét
adnék a felülethez, a csomaglistát pedig szerveroldalon lapoznám, mert a terheléses mérésben ez volt
a leglassabb kérés.

**Mit nem sikerült megvalósítani abból, amit terveztem?** A sötét mód és a valódi képernyőolvasós
próba elmaradt, és az értesítések csak az alkalmazáson belül jelennek meg, e-mailben nem.
