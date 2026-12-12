# ADR-0001 – Különálló, vékony API-gateway a backend előtt

| Mező | Érték |
|---|---|
| Dátum | 2026-03-12 (módosítva: 2026-11-13) |
| Státusz | Elfogadva |
| Döntéshozó | Skulteti Bálint |

## Kontextus

A webes felület és a jövőbeli integrációk egyetlen, stabil API-címet kell, hogy ismerjenek. A belső
API-nak szabadon fejleszthetőnek kell lennie, az adatbázisnak és a backendnek pedig nem szabad
kívülről elérhetőnek lennie. Az első változatban a gateway Spring Cloud OpenFeign klienssel minden
végpontot és DTO-t megismételt – minden backend-változásnál két helyen kellett módosítani, a PATCH
miatt külön HTTP-könyvtár kellett, és a hibák egy része 500-ként érkezett a felülethez.

## Döntés

A `ParcelAPIGateway` **általános, változatlanul továbbító** réteg: minden `/gateway-api/v1/**`
kérést a backend `/api/v1/**` útvonalára küld (JDK HttpClient, Spring `RestClient`), csak
engedélyezett fejlécekkel, és a backend válaszát (a hibákat is) változatlanul adja vissza.
Saját felelőssége: kérés-azonosító, időkorlát (504), elérhetetlenség (502), méretkorlát (413), CORS,
biztonsági fejlécek. Jogosultsági döntést nem hoz.

## Alternatívák

1. **Monolit** (a frontend közvetlenül a backendet hívja) – egyszerűbb, de a backend kívülről
   elérhető lenne, és a publikus szerződés közvetlenül a belső kódhoz kötődne.
2. **Feign-alapú, végpontonként megírt gateway** (az eredeti megoldás) – típusos, de minden
   végpontot és DTO-t duplikál; a duplikáció miatt két helyen kell karbantartani.
3. **Kész gateway termék** (Spring Cloud Gateway, Nginx/Caddy egyedül) – a Caddy a továbbítást
   megoldaná, de a kérés-azonosító, az egységes hibaszerkezet és a readiness-ellenőrzés miatt saját
   kód kellene hozzá; a Spring Cloud Gateway reaktív stacket hozna egy nem reaktív projektbe.

## Következmények

- \+ Új backend-végpont a gateway módosítása nélkül elérhető; nincs duplikált DTO.
- \+ A backend és az adatbázis csak a belső hálózaton érhető el.
- \+ A hibák egységesek: a gateway saját hibái is a backend hibaszerkezetét követik.
- − Egy extra hálózati ugrás (belső hálózaton ~1 ms nagyságrend, [performance.md](../../04_quality/performance.md)).
- − A gateway nem validálja a kérések tartalmát; ez szándékosan a backend dolga.

## Ellenőrzés

- `GatewayProxyTest` (12 teszt valódi HTTP-n, álbackenddel): útvonal, lekérdezés, fejlécek, PATCH/PUT/DELETE, hibák változatlan továbbítása, 504, 413, CORS, biztonsági fejlécek.
- `GatewayBackendDownTest`: 502 belső részlet nélkül, readiness DOWN / liveness UP.
- `scripts/smoke.sh` a teljes láncon (`system-ci.yml`).
