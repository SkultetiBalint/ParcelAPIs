# Hibakezelés

Cél: a rendszer hiba esetén determinisztikusan viselkedjen, a felhasználó értse, mit tegyen, a
fejlesztő pedig a kérésazonosító alapján megtalálja a hibát – belső részlet kiszivárgása nélkül.

## Egységes hibaobjektum

Minden 4xx/5xx válasz (backend, gateway, a biztonsági szűrők 401/403 válaszai is):

```json
{
  "httpStatusCode": 400,
  "ownStatusCode": 2001,
  "message": "Érvénytelen adatok. Javítsd a megjelölt mezőket.",
  "timestamp": "2026-03-02T10:15:30.000Z",
  "path": "/api/v1/parcels",
  "requestId": "7c1f0b7e-4f0a-4c51-9f0e-3b1c2d0e9a11",
  "fieldErrors": [
    { "field": "weight", "message": "A súly nem haladhatja meg az 50 kg-ot" },
    { "field": "parcelNumber", "message": "A csomagszám formátuma érvénytelen (pl. PCL-ABC123)" }
  ]
}
```

Soha nem tartalmazza: kivételosztályt, stack trace-t, SQL-t, a beküldött (hibás) értéket, belső
címet. Megvalósítás: `GlobalExceptionHandler`, `ErrorResponses`, `RestAuthenticationEntryPoint`,
`RestAccessDeniedHandler` (backend); `GatewayExceptionHandler` (gateway).

## Hibakategóriák és kódok

| Kategória | HTTP | Saját kód | Példa üzenet |
|---|---|---|---|
| Nem található | 404 | 1000 útvonal, 1001 ügyfél, 1003 csomag, 1005 automata, 1006 értesítés, 1007 fiók | „A csomag nem található.” |
| Hibás kérés | 400 | 2000 | „Hibás vagy értelmezhetetlen kéréstörzs.” |
| Validációs hiba | 400 | 2001 (+ `fieldErrors`) | „Érvénytelen adatok. Javítsd a megjelölt mezőket.” |
| Üzleti szabály | 400 | 2002 nem megengedett állapotváltás, 2003 automata megtelt, 2004 hibás átvételi kód, 2007 lejárt határidő | „Az automata megtelt: APM-BP02. Válassz másik automatát.” |
| Ütközés | 409 | 2005 foglalt egyedi érték, 2006 párhuzamos módosítás | „Az adatot időközben más módosította. Frissítsd az oldalt, és próbáld újra.” |
| Metódus / formátum | 405 / 415 | 2008 / 2009 | „Nem támogatott tartalomtípus. Használj application/json formátumot.” |
| Túl nagy kérés | 413 | 2010 (gateway) | „A kérés túl nagy.” |
| Hitelesítés | 401 | 3001 nincs vagy lejárt token, 3003 hibás belépési adat | „Hibás felhasználónév vagy jelszó” |
| Jogosultság | 403 | 3002 | „Nincs jogosultságod ehhez a művelethez.” |
| Túl sok kérés | 429 (+`Retry-After`) | 3004 | „Túl sok bejelentkezési kísérlet. Próbáld újra később.” |
| Backend nem elérhető | 502 | 9001 (gateway) | „A szolgáltatás átmenetileg nem érhető el. Próbáld újra később.” |
| Időtúllépés | 504 | 9002 (gateway) | „A szolgáltatás nem válaszolt időben. Próbáld újra később.” |
| Belső hiba | 500 | 9999 | „Váratlan hiba történt. Ha a hiba ismétlődik, jelezd a kérésazonosítóval együtt.” |

Idegen ügyfél rekordjára szándékosan 404 a válasz (nem 403), így a létezése sem derül ki.

## Felhasználónak szóló üzenetek elvei

1. Magyarul, a felhasználó nyelvén (nem „constraint violation”, hanem „A súly nem haladhatja meg az 50 kg-ot”).
2. Megmondja, mit tegyen („Válassz másik automatát”, „Frissítsd az oldalt”, „Jelentkezz be újra”).
3. Mezőhibánál a mező mellett jelenik meg, nem csak összesítve.
4. Biztonsági hibánál nem árul el részletet (hibás jelszó és nem létező felhasználó: ugyanaz az üzenet).

## Leképezés a felületen

- `extractApiErrorMessage` (`shared/error.util.ts`): az egységes objektum `message` mezője; ha nincs
  (pl. hálózati hiba), státusz szerinti magyar szöveg (0 → „Nem sikerült elérni a szervert…”).
- `extractFieldErrors`: `fieldErrors` → mezőnév → üzenet; az űrlap a mező alatt mutatja, `aria-invalid` jelöléssel.
- A hibák élő régióban (`role="alert"`) jelennek meg, így a képernyőolvasó is felolvassa.
- 401 (a bejelentkezésen kívül): `unauthorizedInterceptor` kiléptet, a bejelentkezési oldal „A munkamenet lejárt” üzenetet mutat, majd visszavisz az eredeti oldalra.
- 403: üzenet, a munkamenet megmarad.

## Újrapróbálás

| Helyzet | Újrapróbálás? | Ki teszi |
|---|---|---|
| 502, 504, hálózati hiba (státusz 0) | igen, kézzel („Frissítés” gomb), rövid várakozás után | felhasználó |
| 409 (2006) párhuzamos módosítás | igen, az adat frissítése után | felhasználó (a felület frissít) |
| 429 | igen, a `Retry-After` után | felhasználó |
| 400, 401, 403, 404, 409 (2005) | nem – a kérésen kell változtatni | – |
| Lejárat (ütemezett feladat) hibája | igen, automatikusan a következő futáskor (idempotens) | rendszer |

A szerver nem próbálkozik automatikusan újra a nem idempotens műveleteknél, így egy kérés sem hajtódik végre kétszer.

## Naplózás

- 4xx: `INFO` szinten a saját kóddal (pl. `Ütközés: CONFLICT`), személyes adat nélkül.
- Adatintegritási hiba: `WARN` a teljes kivétellel (a kliens csak az általános üzenetet kapja).
- 5xx: `ERROR` a teljes stack trace-szel és a kérés útvonalával.
- Minden sorban a `requestId`; szerveroldali (5xx) hibánál a felhasználó a hibaüzenetben is látja az elejét
  („Hibaazonosító: 7c1f0b7e”), így bejelentés alapján visszakereshető
  ([observability.md](../05_security_ops/observability.md)).

## Bizonyíték

`GlobalExceptionHandlerTest` (13 hibatípus, „nem szivárog” ellenőrzésekkel), `ContractIT.errorResponseHasStableShape`,
`GatewayBackendDownTest`, `GatewayProxyTest` (504, 413), `error.util.spec.ts`, `login-page.component.spec.ts`
(hibaüzenet megjelenítése), képernyőképek: [ux/screenshots](../ux/screenshots/) (`__error` állapotok).
