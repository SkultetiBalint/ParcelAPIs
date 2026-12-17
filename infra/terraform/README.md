# Terraform — ParcelAPI infrastruktúra

Ez a könyvtár a teljes deployhoz szükséges Hetzner Cloud erőforrásokat
provisionálja. A háttér-döntéseket az [ADR-0004](../../docs/02_architecture/adr/0004-deployment-target.md)
és [ADR-0005](../../docs/02_architecture/adr/0005-iac-terraform-strategy.md) dokumentálja.

## Előfeltételek

- Terraform >= 1.5.0
- [Hetzner Cloud](https://www.hetzner.com/cloud) account + API token (Project → Security → API Tokens)
- SSH kulcs (`ssh-keygen -t ed25519`)
- Domain név (Cloudflare / Namecheap / saját regisztrátor)

## Setup

```bash
cd infra/terraform

# Környezeti változók (nem kerülnek commitba!)
export TF_VAR_hcloud_token="$(cat ~/.secrets/hcloud-token)"
export TF_VAR_ssh_public_key="$(cat ~/.ssh/id_ed25519.pub)"
export TF_VAR_admin_ip_cidr="$(curl -s ifconfig.me)/32"
export TF_VAR_db_password="$(openssl rand -hex 16)"
export TF_VAR_jwt_secret="$(openssl rand -hex 32)"
export TF_VAR_bootstrap_admin_password="$(openssl rand -hex 12)"
export TF_VAR_domain_name="parcelapi.example.hu"

# Init (egyszer)
terraform init

# Plan ellenőrzés
terraform plan -out=plan.out
terraform show plan.out > plan.out.txt
```

## Deploy

```bash
terraform apply plan.out
```

Kimenet:
```
server_ip      = "1.2.3.4"
ssh_command    = "ssh root@1.2.3.4"
app_url        = "https://parcelapi.example.hu"
smoke_endpoint = "https://parcelapi.example.hu/actuator/health"
```

A VM bootstrap (Docker telepítés + repo klón + compose up) ~3-5 percig tart
a `terraform apply` után. A `/opt/parcelapi/.bootstrap-completed` fájl megléte
jelzi, hogy lefutott.

## Smoke teszt

```bash
./scripts/smoke.sh "$(terraform output -raw smoke_endpoint)"
```

## Bontás

```bash
terraform destroy
```

## Költség

| Tétel | Költség |
|---|---|
| Hetzner CPX11 (2 vCPU, 2GB RAM) | ~5 EUR / hó |
| Hetzner IPv4 cím | beleértve |
| Domain (külön regisztrátor) | ~10-30 EUR / év |
| **Becsült összes** | **~75 EUR / év** |

## Biztonsági megjegyzések

- A `terraform.tfstate` érzékeny adatokat tartalmaz — `.gitignore`-ban van!
- A `TF_VAR_*` változókat **soha** ne commit-old.
- Production-ben a state-et S3 / Terraform Cloud backendre érdemes tenni.
- Az `admin_ip_cidr` variable szűkítse az SSH hozzáférést a saját IP-re.
