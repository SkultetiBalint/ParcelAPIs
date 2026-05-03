# ADR-0002 — JWT alapú, stateless hitelesítés választása

| Mező | Érték |
|---|---|
| Státusz | Elfogadva |
| Dátum | 2026-03-18 |
| Döntéshozó | Skulteti Bálint |

## Kontextus

A ParcelAPI rendszernek hitelesíteni kell a kéréseket és három szerepkört kell támogatnia:
ADMIN, OPERATOR, CLIENT. A frontend (Angular) és a backend (Spring Boot) különálló
folyamatok, és az authentikáció megoldása több irányba mehetett:

1. **Session-alapú** (Spring Security default, HTTP cookie session ID-vel)
2. **JWT (JSON Web Token), stateless**
3. **OAuth 2.0 / OpenID Connect** (Keycloak, Auth0)

## Döntés

**JWT-alapú stateless hitelesítést használunk** a `jjwt 0.11.5` könyvtárral. A token
1 órás lejárattal él, a kliens a `Authorization: Bearer <token>` header-rel hitelesíti
a kéréseit. A 3 szerepkör hardcoded user-rel van leképezve a `application.properties`
fájlban (demo célra), környezeti változókkal felülírható.

## Indoklás

### Előnyök

- **Stateless szerver**: nincs session-tárolás, így a backend horizontálisan skálázható.
- **Microservice barát**: a JWT-t a gateway is, a backend is tudja validálni egyszerű
  shared secret-tel.
- **Egyszerű implementáció**: nincs külső OAuth provider, nincs Keycloak konfiguráció.
- **Token-ben tárolt szerepkör**: a backend egy lépésben tudja a role-alapú hozzáférést
  ellenőrizni.

### Hátrányok

- **Token revocation nehéz**: ha egy token kompromittálódik, csak a lejáratig érvényes.
  Mitigáció: rövid lejárat (1 óra), és secret-rotáció lehetséges.
- **Hardcoded users nem skálázódnak**: a 3 demo user csak prototípus céljára jó. A
  shipping-ben ezt egy DB-alapú user-tárolóra kell cserélni.
- **Nincs SSO**: ha integrálni kellene a Microsoft 365-tel vagy Google Workspace-szel,
  ezt át kell írni OAuth-ra. Mitigáció: a `SecurityConfig` és `AuthController` a
  jelenlegi formában könnyen lecserélhető.

## Alternatívák

### Session-alapú

**Előnyei**: standard Spring Security flow, egyszerű revocation.
**Hátrányai**: stateful szerver, sticky session vagy session-replikáció szükséges,
CSRF-védelem külön kérdés a frontend SPA-val.

**Miért nem ezt választottuk**: a microservice gateway pattern miatt a session
megosztása a két service között extra komplexitás.

### OAuth 2.0 / Keycloak

**Előnyei**: ipari standard, SSO támogatás, social login, refresh token, jól dokumentált.
**Hátrányai**: extra service (Keycloak), nagy konfigurációs felület, túlméretezett
egy szakdolgozati projektre.

**Miért nem ezt választottuk**: a tanulási cél a JWT mechanizmus megértése, nem a
Keycloak admin interfész. Plusz egy harmadik service-t kell üzemeltetni.

## Következmények

- A JWT secret kötelező legalább 32 byte hosszú (HMAC-SHA256 igénye).
- A `JwtFilter` minden bejövő kérést elfog és validálja a tokent.
- A frontend `localStorage`-ban tárolja a token-t — XSS érzékeny, de szakdolgozati
  scope-on belüli kompromisszum (nem tárolunk pénzügyi adatot).
- A 3 demo user (`admin`, `apiuser`, `clientuser`) a `compose.yaml`-ban és az
  `application.properties`-ben dokumentált.

## Referenciák

- [JJWT GitHub](https://github.com/jwtk/jjwt)
- [Spring Security Architecture](https://docs.spring.io/spring-security/reference/servlet/architecture.html)
- INT-003 (Gábor, IT vezető) — vendor-lock elkerülése, on-prem deployment
