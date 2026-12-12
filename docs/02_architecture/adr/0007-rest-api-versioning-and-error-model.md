# ADR-0007 – REST API `/api/v1` és egységes hibaobjektum saját hibakódokkal

| Mező | Érték |
|---|---|
| Dátum | 2026-11-13 |
| Státusz | Elfogadva |
| Döntéshozó | Skulteti Bálint |

## Kontextus

A végpontok nem voltak verziózva, a művelet végrehajtóját (`performedBy`) a kliens küldte
paraméterben, és a hibaválaszok egy része a beküldött értéket (`rejectedValue`) vagy belső részletet tartalmazott.

## Döntés

- Erőforrás-alapú REST, minden útvonal `/api/v1` alatt (a gatewayen `/gateway-api/v1`). Nem
  visszafelé kompatibilis változás új verziót (`/api/v2`) kap, a régi egy kiadási ciklusig megmarad.
- Állapotváltás saját végponton (`PATCH /parcels/{id}/status`, `/deliver-to-apm`, `/pickup`, `/return`),
  hogy minden átmenethez saját validáció és jogosultság tartozzon.
- A végrehajtó mindig a hitelesített felhasználó (a token alapján); kliens nem adhatja meg.
- Egyetlen hibaobjektum minden 4xx/5xx esetre: `httpStatusCode`, `ownStatusCode`, `message` (magyar,
  felhasználónak szóló), `timestamp` (UTC), `path`, `requestId`, opcionálisan `fieldErrors[{field, message}]`.
  Belső részlet (kivétel, SQL, stack trace, beküldött érték) soha nem kerül bele.
- Saját hibakódok tartományokra bontva (1xxx nem található, 2xxx kérés/üzleti szabály, 3xxx
  hitelesítés, 9xxx belső/gateway) – [error_handling.md](../../03_design/error_handling.md).
- Az időpontok ISO-8601 UTC formátumúak (`…Z`).
- OpenAPI leírás a kódból (springdoc): `/v3/api-docs`, Swagger UI fejlesztéshez.

## Alternatívák

1. **GraphQL** – rugalmas lekérdezés, de a műveletek (állapotváltások) természetesen REST-esek, és a
   jogosultság mezőszinten bonyolultabb.
2. **RFC 9457 Problem Details** – szabványos, de a saját hibakód és a magyar üzenet így is kiegészítő
   mező lenne; a meglévő frontend-hibakezelés a jelenlegi szerkezetre épül. Későbbi migrációs lehetőség.
3. **Verzió fejlécben** (`Accept: application/vnd…v1+json`) – tisztább URL, de nehezebb kézzel és proxyban kezelni.

## Következmények

- \+ A kliens egyetlen hibakezelővel dolgozik; a hibaüzenet közvetlenül megjeleníthető.
- \+ A dokumentált és a ténylegesen kiszolgált végpontok egyezését teszt ellenőrzi.
- − Minden új végpontot fel kell venni a contract tesztbe (ez szándékos).

## Ellenőrzés

`ContractIT` (az OpenAPI pontosan a dokumentált 26 útvonalat tartalmazza; a hibaobjektum mezői
stabilak), `GlobalExceptionHandlerTest` (13 hibatípus, belső részlet nem szivárog), `api.service.spec.ts`
(a kliens 30 hívása a dokumentált metódusra és útvonalra megy).
