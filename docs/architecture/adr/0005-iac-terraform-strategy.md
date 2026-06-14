# ADR-0005 — IaC (Infrastructure as Code) stratégia: Terraform

| Mező | Érték |
|---|---|
| Státusz | Elfogadva |
| Dátum | 2026-05-03 |
| Döntéshozó | Skulteti Bálint |
| Kapcsolódó | ADR-0004 (Deployment cél) |

## Kontextus

Az ADR-0004 alapján a backend (ParcelAPI + Gateway + PostgreSQL) egy Hetzner
CPX11 VM-en fut Docker compose-szal, a frontend pedig Vercel-en. A
deployment-ot el kell készíteni úgy, hogy:

- Reprodukálható legyen (új környezet 1 paranccsal feláll)
- Verziókövethető (a változásokat git-ben követjük)
- Visszafordítható (`destroy` művelet)
- Más ki tudja deployolni (pl. szakdolgozati értékelő, későbbi fejlesztő)

Két fő szempont:
- A **VM provisionálás** (operációs rendszer, kulcsok, tűzfal, Docker telepítés)
- Az **alkalmazás deploy** (compose file feltöltése, indítása)

## Döntés

**Terraform-ot használunk a VM és kapcsolódó cloud-erőforrások (DNS, tűzfal,
SSH kulcs) provisionálására**, az alkalmazás-szintű deploy pedig egy kis
shell script vagy `cloud-init` user-data, amelyet a Terraform inject-el a VM-be.

```
infra/
├── terraform/
│   ├── main.tf            # Hetzner provider, VM, tűzfal, SSH kulcs
│   ├── variables.tf       # konfigurálható értékek
│   ├── outputs.tf         # public IP, SSH parancs
│   ├── cloud-init.yaml    # VM első indulásakor: Docker telepítés, repo klón
│   ├── plan.out           # `terraform plan` kimenete (artefaktum)
│   └── README.md          # használati útmutató
```

A `terraform plan` kimenetét `plan.out` artefaktumként eltároljuk, hogy a
review során látható legyen a tervezett változás. A védés előtt
`terraform apply` futtatja a tényleges provisionálást.

## Indoklás

### Miért Terraform?

- **Provider-független**: ma Hetzner, holnap AWS / Azure / DigitalOcean,
  ugyanaz a stack, csak a provider blokk változik.
- **Magas absztrakció**: nem kell shell scripteket írni VM létrehozáshoz.
- **State tracking**: a `terraform.tfstate` rögzíti, mi van kint, így a
  módosítások biztonságosak (`plan` mutatja a delta-t apply előtt).
- **Tanuláshoz**: ipari standard, érdemes ismerni.

### Miért NEM csak shell script / Ansible?

- Shell: nincs state, ha félig fut le, manuális helyreállítás kell.
- Ansible: agent-szerű, focuslja a *konfig management*-et, de a VM létrehozás
  hozzá nem alapfunkció (a `community.hetzner` modul kísérleti).

### Miért NEM Pulumi / CDK?

- Pulumi: TypeScript / Python alapú, izgalmas, de kisebb a community és a
  tooling. Szakdolgozati projektben a Terraform + HCL elég jól érthető.

## Konkrét felépítés

### `infra/terraform/main.tf`

Tartalmaz:
- `hcloud` provider (Hetzner Cloud) tokennel környezeti változóból
- `hcloud_ssh_key` — a fejlesztő publikus SSH kulcsa
- `hcloud_server` — CPX11 VM, image: `ubuntu-22.04`, location: `fsn1`
  (Falkenstein, EU)
- `hcloud_firewall` — bejövő 22 (SSH, csak az admin IP-ről), 80, 443 (HTTP/S)
- `cloud-init` user-data, ami:
  - Docker és docker-compose-plugin telepítése
  - `git clone` a projekt repository-ra
  - `.env` fájl generálása a Terraform változókból (DB jelszó, JWT secret)
  - `docker compose -f docker-compose.prod.yaml up -d` indítás

### `infra/terraform/variables.tf`

```hcl
variable "hcloud_token"       { sensitive = true }
variable "ssh_public_key"     {}
variable "admin_ip_cidr"      { default = "0.0.0.0/0" }
variable "db_password"        { sensitive = true }
variable "jwt_secret"         { sensitive = true }
variable "domain_name"        {}
```

### `infra/terraform/outputs.tf`

```hcl
output "server_ip"   { value = hcloud_server.app.ipv4_address }
output "ssh_command" { value = "ssh root@${hcloud_server.app.ipv4_address}" }
output "app_url"     { value = "https://${var.domain_name}" }
```

### Plan artefaktum

A `terraform plan -out=plan.out` kimenete bekerül a repo-ba (binary file).
A `plan.out.txt` (`terraform show plan.out > plan.out.txt`) emberi olvasásra
alkalmas változatot is biztosít.

## Workflow

```bash
# Setup (egyszer):
cd infra/terraform
export TF_VAR_hcloud_token="$(cat ~/.secrets/hcloud-token)"
export TF_VAR_db_password="..."
export TF_VAR_jwt_secret="..."
terraform init

# Minden változás előtt:
terraform plan -out=plan.out
terraform show plan.out > plan.out.txt
git add plan.out plan.out.txt
git commit -m "infra: bumpoljuk a VM méretét CPX11 -> CPX21"

# Tényleges deploy:
terraform apply plan.out

# Bontás (szakdolgozat után):
terraform destroy
```

## Következmények

### Pozitív

- Új környezet 5 percen belül feláll (`terraform apply`).
- A repo egyetlen forrás-igazsága a teljes infrastruktúrának.
- `destroy`-jal tisztán bontható.
- A védés napján a VM 1 paranccsal indítható, ha a budget szempontjából
  megéri csak akkor futtatni.

### Negatív / kockázatok

- **Titkok kezelése**: a `TF_VAR_*` környezeti változók fontosak, nem szabad
  őket commit-olni. Mitigáció: `.gitignore`-ban a `*.tfvars` és `terraform.tfstate`,
  plus `.envrc` template a setup útmutatóban.
- **State file biztonsága**: a `terraform.tfstate` érzékeny adatokat tartalmaz
  (titkok, IP-k). Mitigáció: NEM commitoljuk; szakdolgozati céllal lokálisan
  tartjuk. Production-ben S3 / Terraform Cloud backend lenne.
- **Cloud-init hibák**: ha a Docker telepítés failel a VM-en, a Terraform
  azt nem tudja észrevenni. Mitigáció: `health-check` script a setup végén
  visszajelez egy fájllal.

## Alternatívák

### A) Csak shell script (`scripts/provision.sh`)

**Előnye**: nem kell Terraform telepítés.
**Hátránya**: idempotencia hiánya, állapot nincs követve, ujradeploy nehéz.
**Miért nem**: szakdolgozati projektben a Terraform tanulás-érték nagyobb.

### B) Ansible playbook

**Előnye**: konfigurációkezelésben erős.
**Hátránya**: a VM létrehozás (Hetzner) modul gyenge, plusz Ansible-t
külön kell telepíteni.
**Miért nem**: Terraform jobban illik a "infra létrehozás", Ansible a
"szervert beállít" feladatra. Csak az elsőre van szükségünk.

### C) Hetzner Cloud Console (kézi)

**Előnye**: gyors első alkalommal.
**Hátránya**: nem reprodukálható, nincs verziókövetés.
**Miért nem**: szakdolgozati elvárás az IaC.

## Referenciák

- [Terraform Hetzner Provider](https://registry.terraform.io/providers/hetznercloud/hcloud/latest/docs)
- [cloud-init dokumentáció](https://cloudinit.readthedocs.io/)
- ADR-0004 (Deployment cél)
