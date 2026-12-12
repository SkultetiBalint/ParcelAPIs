# C4: Context, Container és telepítési nézet

A diagramok forrása Mermaid (`diagrams/*.mmd`), a képek ebből készülnek:
`npx -p @mermaid-js/mermaid-cli mmdc -i diagrams/c4_container.mmd -o diagrams/c4_container.svg`.

## 1. Context

![C4 Context](diagrams/c4_context.svg)

| Elem | Felelősség |
|---|---|
| Adminisztrátor | fiókok, automaták és ügyfelek kezelése, teljes áttekintés |
| Operátor | csomagok rögzítése, szállítási állapot, kiszállítás, átvétel rögzítése, visszaküldés |
| Ügyfél | saját (feladott és neki címzett) csomagok, átvételi kód, értesítések |
| ParcelAPI rendszer | a csomag-életciklus és a csomagautomata-hálózat kezelése |
| Let's Encrypt | TLS-tanúsítvány (a Caddy automatikusan kéri és megújítja) |
| GitHub / Actions | forráskód, CI minőségkapuk; a VM telepítéskor innen klónoz |
| Hetzner Cloud | a VM és a hálózati tűzfal (Terraform kezeli) |

A rendszernek nincs futásidejű külső üzleti függősége (fizetés, e-mail, térkép).

## 2. Container

![C4 Container](diagrams/c4_container.svg)

| Container | Technológia | Felelősség | Kód |
|---|---|---|---|
| **web** | Caddy 2 + Angular 22 SPA | a felület kiszolgálása, TLS, biztonsági fejlécek, `/gateway-api/*` továbbítása; az egyetlen kívülről elérhető konténer | `ParcelFrontend/` (`Dockerfile`, `Caddyfile`) |
| **gateway** | Spring Boot 3.5 | egyetlen API-belépési pont: `/gateway-api/v1/**` → `/api/v1/**`, kérés-azonosító, időkorlát (504), méretkorlát (413), CORS, a backend hibáinak változatlan továbbítása | `ParcelAPIGateway/` |
| **parcel-api** | Spring Boot 3.5, JPA, Flyway | REST API, **hitelesítés és jogosultság (auth boundary)**, üzleti szabályok, állapotgép, ütemezett lejárat, audit | `ParcelAPI/` |
| **db** | PostgreSQL 16 | minden tartós adat (séma: Flyway) | `ParcelAPI/src/main/resources/db/` |

**Auth boundary:** a token ellenőrzése és minden jogosultsági döntés a `parcel-api`-ban történik
(URL-szabályok + `@PreAuthorize`, minden kérésnél az adatbázisban tárolt aktuális szerepkörrel). A
gateway és a web nem hoz jogosultsági döntést, így nem is kerülhetők meg.

**Adattárolás:** kizárólag a `db` konténer kötetében (`db-data`). A böngésző csak a munkamenet
tokenjét tárolja `sessionStorage`-ban ([ADR-0002](adr/0002-jwt-stateless-authentication.md)).

| Kapcsolat | Irány | Protokoll |
|---|---|---|
| böngésző → web | be | HTTPS, JSON/REST, `Authorization: Bearer` |
| web → gateway | belső | HTTP (docker hálózat) |
| gateway → parcel-api | belső | HTTP, `X-Request-Id`, `X-Forwarded-For` |
| parcel-api → db | belső | JDBC/TCP 5432 |

## 3. Telepítési nézet

![Telepítés](diagrams/deployment.svg)

| Környezet | Hol fut | Hogyan indul |
|---|---|---|
| Helyi | fejlesztői gép, Docker | `docker compose up -d --build` (demó adatokkal), vagy `mvnw spring-boot:run` + `npm start` |
| CI | GitHub Actions runner | `system-ci.yml`: compose + füstteszt + Trivy |
| Éles | Hetzner CPX11 VM (Terraform, cloud-init) | `docker compose -f compose.yaml -f compose.prod.yaml up -d --build` |

Részletek: [deploy_runbook.md](../05_security_ops/deploy_runbook.md).
