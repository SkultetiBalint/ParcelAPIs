# Telepítés és üzemeltetés (runbook)

## Környezetek

| Környezet | Cél | Adat | Indítás |
|---|---|---|---|
| Helyi | fejlesztés, demó | demó (`SPRING_PROFILES_ACTIVE=demo`) | `docker compose up -d --build` |
| CI | minden push: build, tesztek, füstteszt | demó, eldobható | `system-ci.yml` |
| Éles | Hetzner CPX11 VM | valós, demó nélkül (`prod`) | Terraform + `compose.prod.yaml` |

Staging környezet nincs; a CI rendszertesztje ugyanazt a compose-t futtatja, mint az éles környezet.

## Konfiguráció és titkok

- Minden beállítás környezeti változó; a teljes lista és jelentése: [`.env.example`](../../.env.example).
- Helyben: `cp .env.example .env`, majd kitöltés (`openssl rand -hex 32` a JWT titokhoz).
- Élesben a `.env`-et a cloud-init írja (0600) a Terraform `TF_VAR_*` változóiból; GitHub Actionsben a titkok GitHub Secrets-ben vannak (`HCLOUD_TOKEN`, `DB_PASSWORD`, `JWT_SECRET`, `BOOTSTRAP_ADMIN_PASSWORD`, `SSH_PUBLIC_KEY`, `ADMIN_IP_CIDR`).
- Rétegek: `application.properties` (alapértékek, titok nélkül) → profil (`application-demo/dev/test.properties`) → környezeti változók.
- A git-előzmény korai (2026. január–május) commitjaiban fejlesztői alapértékek szerepeltek (adatbázis-jelszó és
  JWT-kulcs minta az `application.properties`-ben és a régi compose-fájlban). Éles telepítés nem történt, így éles
  rendszerben nem voltak használatban; 2026 decemberében kikerültek, azóta a titkoknak nincs alapértéke, a
  `compose.yaml` nélkülük el sem indul. Éles telepítéskor minden titkot újonnan kell generálni (lásd fent).

## Első telepítés (éles)

Előfeltétel: Hetzner API token, domain (A rekord a VM IP-jére a `terraform apply` után), SSH kulcs, Terraform ≥ 1.5.

```bash
cd infra/terraform
export TF_VAR_hcloud_token=… TF_VAR_ssh_public_key="$(cat ~/.ssh/id_ed25519.pub)" \
       TF_VAR_admin_ip_cidr="$(curl -s ifconfig.me)/32" TF_VAR_db_password="$(openssl rand -hex 16)" \
       TF_VAR_jwt_secret="$(openssl rand -hex 32)" TF_VAR_bootstrap_admin_password="$(openssl rand -base64 18)" \
       TF_VAR_domain_name=parcelapi.example.hu TF_VAR_repository_ref=v1.0.0
terraform init
terraform plan -out=plan.out && terraform show -no-color plan.out > plan.out.txt
terraform apply plan.out
terraform output server_ip          # → DNS A rekord beállítása
```

A cloud-init 3–6 perc alatt telepít és indít (`/opt/parcelapi/.bootstrap-completed`). Ellenőrzés:

```bash
ssh root@$(terraform output -raw server_ip) 'cd /opt/parcelapi/repo && docker compose ps'
SMOKE_ADMIN_USER=admin SMOKE_ADMIN_PASSWORD=… ./scripts/smoke.sh https://parcelapi.example.hu
```

Az ügyfél-ellenőrzésekhez élesben először hozz létre egy teszt ügyfelet és fiókot, vagy hagyd figyelmen kívül azt a két sort.

## Frissítés (új verzió)

```bash
ssh root@<ip>
cd /opt/parcelapi/repo
./scripts/backup-db.sh /opt/parcelapi/backups          # 1. mentés
git fetch --tags && git checkout v1.1.0                 # 2. új verzió
docker compose -f compose.yaml -f compose.prod.yaml up -d --build --wait   # 3. Flyway migráció indításkor
docker compose -f compose.yaml -f compose.prod.yaml ps  # 4. minden "healthy"
```

**Verziózás:** szemantikus verzió git tag (`vMAJOR.MINOR.PATCH`), a `CHANGELOG.md`-ben leírva; az
alkalmazás verziója a `/actuator/info` (`app.version`) végponton látszik (belső hálózaton:
`docker compose exec web wget -qO- http://parcel-api:8081/actuator/info`).

## Rollback

1. Kód: `git checkout <előző tag>` és `docker compose … up -d --build --wait`.
2. Ha az új verzió migrációt futtatott, és az előző verzió nem kompatibilis vele: mentés visszaállítása (lent), majd 1.

## Mentés és visszaállítás

- Automatikus: naponta 02:30, `scripts/backup-db.sh`, 14 nap megőrzés (`/etc/cron.d/parcelapi-backup`).
- Visszaállítás:

```bash
cd /opt/parcelapi/repo
scripts/restore-db.sh /opt/parcelapi/backups/parcelapi-<időbélyeg>.sql.gz
```

A szkript leállítja a `parcel-api`, `gateway` és `web` konténert, a mentést `psql -v ON_ERROR_STOP=1`
módban tölti vissza (az első hibánál megáll), majd újraindít, és megvárja az egészséges állapotot.
A mentés `--clean --if-exists` módban készül, így a visszatöltés a mentés utáni adatokat felülírja.
A folyamatot a [`restore-ci.yml`](../../.github/workflows/restore-ci.yml) munkafolyamat próbálja ki:
mentés, az összes tábla kiürítése, visszaállítás, a táblánkénti sorszámok összevetése és füstteszt.

Visszaállítási próba eredménye (CI, 2026-12-14, [restore-ci futás](https://github.com/SkultetiBalint/ParcelAPIs/actions/runs/49252265119)): a mentés 8130 bájt
(tömörítve), 215 ms alatt készült el; az összes tábla kiürítése után a visszaállítás – leállítás,
visszatöltés, újraindítás az egészséges állapotig – 33,5 s volt; mind a 8 tábla sorszáma egyezett a
mentés előttivel (254 sor), és a füstteszt a visszaállított rendszeren 15/15 lett. A próba a demó
adatbázison futott; éles méretű adatnál a visszatöltés ideje a mérettel nő.

## Incidensek

### I-1: Az API 5xx hibákat ad tömegesen, vagy nem válaszol

- **Tünet:** a felületen „A szolgáltatás átmenetileg nem érhető el” (502/9001) vagy „nem válaszolt időben” (504/9002); a gateway naplójában `A backend nem érhető el` / `nem válaszolt időben`.
- **Gyors diagnózis:**
  1. `docker compose -f compose.yaml -f compose.prod.yaml ps` – melyik konténer nem `healthy`?
  2. `docker compose … logs --since 15m parcel-api | grep '"level":"ERROR"'` – a hibaüzenetben lévő `requestId` alapján a kérés teljes útja: `docker compose … logs | grep <requestId>`.
  3. `docker stats --no-stream` – memória/CPU; `df -h` – lemez.
- **Ideiglenes megoldás:** `docker compose … restart parcel-api`; ha memória fogy, `JAVA_TOOL_OPTIONS` csökkentése vagy nagyobb VM (`server_type`).
- **Végleges javítás:** a hibás kérés reprodukálása tesztben (a `requestId` szerinti napló alapján), javítás, új kiadás.

### I-2: Megszakad az adatbázis-kapcsolat

- **Tünet:** a backend readiness DOWN, a naplóban `HikariPool … Connection is not available` / `Connection refused`; a gateway 502-t ad.
- **Gyors diagnózis:** `docker compose … ps db`, `docker compose … logs --tail 100 db`; lemez: `df -h` (a PostgreSQL leáll, ha betelik); `docker compose … exec db pg_isready`.
- **Ideiglenes megoldás:** `docker compose … restart db` (a kapcsolatkészlet magától újracsatlakozik); lemezhiánynál régi mentések és Docker-képek törlése: `docker image prune -f`.
- **Végleges javítás:** lemezfigyelés riasztással, mentések külső tárolóra, szükség esetén nagyobb kötet.

### I-3: A felhasználók nem tudnak bejelentkezni

- **Tünet:** 401 (3003) helyes jelszóval, vagy 429 (3004).
- **Gyors diagnózis:** a naplóban `Sikertelen bejelentkezési kísérlet` gyakorisága; letiltott-e a fiók (`SELECT username, enabled FROM app_users`); változott-e a `SECURITY_JWT_SECRET` (régi tokenek 401-et adnak – ez várt).
- **Ideiglenes megoldás:** 429 esetén várni (`Retry-After`) vagy a backend újraindítása (a számláló memóriában van); fiók engedélyezése az admin felületen.
- **Végleges javítás:** ha támadás: IP tiltás a tűzfalon, korlát szigorítása (`LOGIN_RATE_LIMIT_*`).

### I-4: Lejárt TLS-tanúsítvány

- **Tünet:** a böngésző tanúsítványhibát jelez.
- **Diagnózis:** `docker compose … logs web | grep -i acme` (DNS, 80-as port elérhetősége).
- **Megoldás:** a DNS és a tűzfal (80/443) javítása után `docker compose … restart web`.
