> **Történeti anyag.** Ezek a vázlatok a fejlesztés elején (v0.2) készültek. A megvalósított
> felület, a valódi képernyőképek és az eltérések indoklása: [docs/ux/README.md](../docs/ux/README.md).
> Az itt hivatkozott tesztek és végpontok egy része azóta átalakult (aktuális lista:
> [scope_contract.md](../docs/01_product/scope_contract.md)).

# Wireframe-ek — ParcelAPI fő flow

A `wireframes/` mappa a ParcelAPI fő felhasználói folyamatát illusztrálja. A
képek SVG formátumban érkeznek (`*.svg`), és **PNG-be exportálandók a
végleges leadáshoz** (a validátor PNG/JPG ≥ 1200 px-et vár). Az export
módszerét a fájl alján tudod megnézni.

A wireframe-ek a [Spec v0.2](../docs/spec/product_spec_v0.2.md) Fő AC-it és a
[user story-kat](../docs/spec/user_stories.md) kötik a vizuális tervhez.

## 01-main-flow.svg → 01-main-flow.png

**Cél:** A felhasználó (operátor) áttekintheti a meglévő csomagokat,
kiválaszthatja a részletekhez, és új csomagot hozhat létre.

**Interakciók:** keresés szövegmező, állapot-szűrő chip-ek, csomag kártyára
kattintás (kijelöl), "Új csomag" CTA, kiszállítás / átvétel paneles műveletek.

**Állapotok:** normál (lista + részlet), kijelölt csomag (`PCL-DEMO01` átvehető),
átvételi kód kiemelten látható (DEMO1234), két oldalpanel az operátori
műveletekhez.

**Hivatkozások:** US-03 / AC-3.1 (sikeres létrehozás), US-04 / AC-4.1 (deliver),
US-05 / AC-5.1 (pickup); tesztek: `tests/acceptance/parcel_pickup.feature`,
`ParcelServiceTest.createParcel_success`, `ParcelServiceTest.deliverParcelToApm_success`.

**Tesztötlet:** játssza el a flow-t Playwright-tal (`PCL-DEMO01` kiválasztása →
átvételi kód `DEMO1234` beírása → "Átvétel megerősítése" → toast-ban siker).

---

## 02-empty-state.svg → 02-empty-state.png

**Cél:** Az új felhasználó (akinek még nincs csomagja) értse, mi a következő
lépés.

**Interakciók:** "Új csomag létrehozása" CTA gomb (US-03 form-ját nyitja),
opcionális "Olvasd el a kezdés útmutatóját" link.

**Állapotok:** üres adat (nincs egyetlen csomag sem). A kártya középre
igazított ikonnal és magyarázattal.

**Hivatkozások:** US-02 / AC-2.1 (üres állapot megértése); tesztek:
`tests/acceptance/empty_state.feature`.

**Tesztötlet:** üres adatbázissal nyiss meg `/parcels`-t, ellenőrizd a
"Nincs még csomag" szöveget és a CTA jelenlétét.

---

## 03-error-state.svg → 03-error-state.png

**Cél:** A felhasználó hibás műveletnél (rossz pickup kód) érthető, segítő
visszajelzést kapjon, és gyors visszautat találjon.

**Interakciók:** "Próbáld újra" gomb, súgó link, toast bezárás (×).

**Állapotok:** hiba — a form mező pirossal kiemelve mezőszintű üzenettel
("⚠ Az átvételi kód formátuma érvénytelen"), toast a jobb felső sarokban
("Az átvétel nem sikerült — Invalid pickup code"), inline help kártya
javaslatokkal.

**Hivatkozások:** US-05 / AC-5.2 (hibás kód) és NFR-4 (egységes hibaválasz);
tesztek: `ParcelServiceTest.pickupParcel_wrongCode_throws`,
`tests/acceptance/parcel_pickup.feature`.

**Tesztötlet:** írj be `WRONG999`-et és kattints a "Megerősítés"-re,
ellenőrizd a toast szövegét és a mezőszintű piros állapotot.

---

## 04-form-validation.svg → 04-form-validation.png

**Cél:** Új csomag létrehozó űrlap: a felhasználó rögtön lássa a hibás
mezőket beküldés ELŐTT.

**Interakciók:** mezők kitöltése (email, súly, méret), Mégse / Létrehozás
gombok, modális bezárás (×).

**Állapotok:**
- **valid mezők**: csomagszám (`PCL-ABC123`), címzett email, automata, méret
- **invalid mezők (piros)**: feladó email (`teszt-rossz`), súly (`0,00`)
- **submit gomb disabled** (szürke), amíg van invalid mező
- **siker toast preview** a jobb felső sarokban (alternatív állapot)
- **mobil preview** thumbnail bal oldalon — reszponzív szerkezet jelzése

**Hivatkozások:** US-03 / AC-3.2 (validációs hibák); tesztek:
`ParcelControllerTest.createParcel_validationError`,
`GlobalExceptionHandlerTest.invalidParcelCreate_returnsFieldErrorList`.

**Tesztötlet:** nyisd meg a modálist, írj be `teszt-rossz`-t a feladó
mezőbe + `0`-t a súly mezőbe, ellenőrizd hogy a Létrehozás gomb disabled,
és minden hiba megjelenik a megfelelő mezőnél.

---

## 05-dashboard.svg → 05-dashboard.png

**Cél:** Áttekintő képernyő — admin/operátor szempontjából rögtön látható
a hálózat állapota.

**Interakciók:** Frissítés gomb (jobb felső), oszlopdiagram hover (tooltip a
napi értékkel), top automaták kattintás (navigáció /apms-re).

**Állapotok:** normál (4 stat kártya, 14 napos oszlopdiagram, státusz
lebontás progressz csíkkal). Az Üres állapot (0 csomag) NULL adatra is
működik — a chart kártya 0 értéket mutat minden oszlopon.

**Hivatkozások:** US-08 (Dashboard) + NFR-1 (válaszidő); a backend a
`GET /api/dashboard/summary` endpointot használja.

**Tesztötlet:** indítsd el üres DB-vel, ellenőrizd hogy a stat kártyák 0-t
mutatnak, és a chart "Nincs még csomag" üzenetet ad. Aztán seedeld be a
demo adatokat és nézd, hogy a számok megjelennek.

---

## Hogyan készítsd a végleges PNG-eket?

**Az SVG fájlok 1280×800 px viewBox-szal készültek**, ami megfelel a
kurzus 1200 px minimum elvárásának. A PNG exporthoz több lehetőség van:

### A) Inkscape (Windows / Mac / Linux, ingyenes)

```powershell
# 1) Telepítsd: https://inkscape.org/release/
# 2) PowerShellben:
cd C:\Users\PC\Desktop\Szakdoga\ParcelAPI\wireframes
foreach ($f in Get-ChildItem -Filter *.svg) {
    & "C:\Program Files\Inkscape\bin\inkscape.exe" `
        --export-type=png `
        --export-width=1280 `
        --export-filename="$($f.BaseName).png" `
        $f.FullName
}
```

### B) Online konverter (legegyszerűbb, ha nem telepítenél semmit)

1. Nyisd meg: <https://cloudconvert.com/svg-to-png>
2. Tölts fel minden `.svg` fájlt
3. Állítsd a "Width"-et **1280**-ra (vagy hagyd auto-n, mert a viewBox már
   1280)
4. Töltsd le mindet
5. Másold be a `wireframes/` mappába

### C) Böngészővel (ChromeDevTools screenshot)

1. Nyisd meg az SVG-t Chrome-ban (drag-and-drop)
2. F12 → Device Toolbar → 1280×800
3. Cmd/Ctrl+Shift+P → "Capture full size screenshot"
4. Mentsd el `wireframes/01-main-flow.png` néven

### D) VS Code SVG preview + Snipping Tool

1. VS Code-ban telepítsd a "SVG Preview" extension-t
2. Nyisd meg az SVG-t, Ctrl+Shift+V
3. Windows Snipping Tool (Win+Shift+S) — egyszerű képernyőkép
4. **Figyelem**: ezzel a felbontás kisebb lehet, mint 1200 px. Ne ezt
   használd, ha bizonytalan — válaszd a B) opciót.

---

## Validátor minimum

A kurzus elvárja:
- ✅ Minimum 3 képernyő — itt **5** van (4 + 1 dashboard)
- ✅ Normál + üres + hiba állapot mind szerepel
- ✅ Story / AC referencia minden képen (jobb felső sarokban tag)
- ✅ Kísérő README minden képhez
- ✅ Technikai minimum: **PNG export után** ≥ 1200 px széles, ≥ 10 KB
  (a PNG mérete kb. 80-200 KB lesz az SVG-ből konvertálva)
