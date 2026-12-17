# Fenyegetésmodell (STRIDE)

## Támadási felület

| Belépési pont | Elérhető | Védelem |
|---|---|---|
| `https://<domain>/` (felület) | bárki | statikus fájlok, CSP és biztonsági fejlécek (Caddy) |
| `https://<domain>/gateway-api/v1/auth/login` | bárki | IP-alapú korlát, azonos válasz hibás névre/jelszóra, BCrypt |
| `https://<domain>/gateway-api/v1/public/**` | bárki | csak aggregált szám, személyes adat nincs |
| `https://<domain>/gateway-api/v1/**` (többi) | bejelentkezett felhasználó | JWT + szerepkör + adatszűkítés (backend) |
| Admin funkciók (fiókok, automaták, törlés) | ADMIN | URL-szabály + `@PreAuthorize` |
| SSH (22) | csak az admin IP | Hetzner tűzfal + ufw, kulcsos belépés, fail2ban |
| Backend, gateway, adatbázis portjai | **nem** publikusak (csak a docker hálózaton) | compose: nincs publikált port élesben |
| CI/CD, függőségek | GitHub | Trivy, Dependabot, titkok a GitHub Secretsben |

## Fenyegetések

| # | STRIDE | Fenyegetés | Hatás | Valószínűség | Mitigáció (hol a kódban) | Maradó kockázat | Ellenőrzés |
|---|---|---|---|---|---|---|---|
| T1 | Spoofing | jelszó-próbálgatás a bejelentkezésen | fiókátvétel | közepes | IP-alapú korlát (`LoginRateLimiter`, 429), BCrypt, erős kezdő jelszó-szabály (`UserCreateDTO`), azonos hibaüzenet és időzítés (`AuthService` dummy hash) | elosztott (sok IP-ről) támadás; MFA nincs | `LoginRateLimiterTest`, `AuthIT.tooManyAttempts…`, `AuthServiceTest.unknownUser…` |
| T2 | Spoofing / Tampering | hamisított vagy módosított JWT (pl. `role: ADMIN`, `alg: none`) | jogosultság-emelés | alacsony | HS256, ≥32 bájtos titok környezeti változóból, aláírás-ellenőrzés, a szerepkör mindig az adatbázisból (`JwtAuthenticationFilter`) | a titok kiszivárgása (titokkezelés: T7) | `JwtServiceTest` (módosított tartalom, aláírás nélküli, idegen kulcs, lejárt) |
| T3 | Elevation of privilege / Information disclosure | ügyfél más ügyfél csomagját, kódját, értesítését kéri le (IDOR) | személyes adat, illetéktelen átvétel | közepes | adatszűkítés a service-ben (`getVisibleParcel`, `isReceiver`, `markAsRead`), idegen rekord 404; URL- és metódusszintű szerepkörszabályok (`SecurityConfig`, `@PreAuthorize`) | – | `ParcelScopingIT`, `SecurityIT` (27 eset) |
| T4 | Elevation of privilege | az átvételi kód kitalálása / kiolvasása | illetéktelen átvétel | alacsony | 8 jel, 32 elemű ábécé, `SecureRandom` (~1,1·10¹² kombináció); a kód nincs a listában, csak a címzett kérheti le; időzítés-független összehasonlítás (`MessageDigest.isEqual`) | az átvételi végpontnak nincs külön próbálkozási korlátja (bejelentkezés kell hozzá, és a próbálkozás naplózva van) | `PickupCodeGeneratorTest`, `ParcelServiceTest.Pickup`, `ParcelScopingIT` |
| T5 | Information disclosure | belső részlet (stack trace, SQL, beküldött érték) a hibaválaszban | a támadó a rendszer felépítését ismeri meg | közepes | `GlobalExceptionHandler`, `GatewayExceptionHandler`: egységes, általános üzenet; Actuator részletek nélkül, csak belső hálózaton | – | `GlobalExceptionHandlerTest`, `GatewayBackendDownTest`, `ActuatorIT.otherActuatorEndpointsAreNotExposed` |
| T6 | Tampering / XSS | szkript befecskendezése (pl. ügyfélnévben), kattintás-eltérítés | munkamenet-lopás | alacsony | Angular sablon-escapelés (nincs `innerHTML`), szigorú CSP (`script-src 'self'`), `X-Frame-Options: DENY`, `frame-ancestors 'none'` (Caddy, gateway) | a token `sessionStorage`-ban van, sikeres XSS esetén elérhető | `GatewayProxyTest.securityHeadersArePresent`; ESLint |
| T7 | Information disclosure | titok a repóban vagy a naplóban | teljes kompromittálás | közepes | minden titok `.env`/GitHub Secrets; `.gitignore`; Trivy secret-scan; nincs alapértelmezett jelszó; napló személyes adat és token nélkül | a fejlesztő gépén lévő `.env` | `system-ci.yml` (Trivy), kézi audit |
| T8 | Denial of service | nagy kéréstörzs, lassú backend, sok kérés | elérhetetlenség | közepes | méretkorlát 1 MB (Caddy, gateway 413), időkorlátok (gateway 2 s / 15 s), konténer-újraindítás, Docker naplóforgatás | volumetrikus támadás ellen nincs védelem (CDN/WAF nincs) | `GatewayProxyTest.tooLargeBody…`, `…slowBackend_is504` |
| T9 | Repudiation | egy művelet végrehajtója nem bizonyítható | vita, visszaélés | alacsony | auditnapló minden módosító műveletről a **token szerinti** felhasználóval (a kliens nem adhatja meg); nyomkövetés `createdBy` | az admin közvetlen DB-hozzáféréssel módosíthat | `ParcelLifecycleIT` (audit és `createdBy` ellenőrzése) |
| T10 | Spoofing | hamis `X-Forwarded-For` a bejelentkezési korlát megkerülésére | korlát kijátszása | közepes | a kliens IP-t a Tomcat RemoteIpValve határozza meg, csak belső proxytól fogad el fejlécet (`server.forward-headers-strategy=native`, `ClientIpResolver`) | – | `AuthIT` (IP szerinti korlát) |
| T11 | Tampering | sérülékeny függőség | ismert támadás | közepes | Dependabot heti frissítés, Trivy (kritikus/magas → CI bukik), frissített főverziók (Spring Boot 3.5 – a 3.x utolsó ága, Angular 22); a Spring Boot 4.x-re váltás tervezett ([tech_debt.md](../02_architecture/tech_debt.md)) | 0-day | `system-ci.yml`; az első Trivy-futás 6 magas kockázatú találata javítva ([V-18](../07_ai/verification_log.md)) |

## Biztonsági alapkövetelmények a kódban

| Követelmény | Megvalósítás |
|---|---|
| Nincs beégetett titok | `application.properties` csak környezeti változókra hivatkozik; JWT titok nélkül nem indul (`JwtProperties` `@NotBlank`, `JwtService` hossz-ellenőrzés). A README-ben szereplő demó fiókok jelszavai nyilvános tesztadatok: csak a `demo`/`dev` profil seed-migrációja (`db/seed`) hozza létre őket, a `prod` profil Flyway-útvonalán nincs seed. A tesztkonfiguráció kulcsa (`application-test.properties`) csak a tesztekhez való |
| Bemenet-validáció | Bean Validation minden DTO-n; kliensoldalon azonos szabályok (Reactive Forms); DB CHECK megszorítások |
| Hitelesítés és jogosultság | backend oldalon, két rétegben; a felület szűrése csak kényelmi |
| Hibában nincs belső részlet | egységes hibakezelő (backend, gateway) |
| Függőségek | Trivy + Dependabot |
