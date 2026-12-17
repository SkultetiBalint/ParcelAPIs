# ADR-0005 – Infrastruktúra kódként: Terraform + cloud-init

| Mező | Érték |
|---|---|
| Dátum | 2026-05-03 (módosítva: 2026-11-13) |
| Státusz | Elfogadva |
| Döntéshozó | Skultéti Bálint |

## Kontextus

Az éles VM-et reprodukálhatóan kell létrehozni. Az első változatban az SSH bárhonnan elérhető volt
(alapértelmezett `0.0.0.0/0`), az admin jelszónak volt alapértéke, a klónozott repó címe hibás volt,
és a CI plan-lépése `|| true` miatt sosem bukott el.

## Döntés

- Terraform (`hetznercloud/hcloud`) hozza létre a VM-et (Ubuntu 24.04), az SSH-kulcsot és a tűzfalat
  (80/443 mindenkinek, 22 csak a kötelezően megadott admin CIDR-ről; a `0.0.0.0/0` validációs hiba).
- A cloud-init telepíti a Dockert, beállítja az ufw-t és az automatikus biztonsági frissítéseket,
  megírja a `.env`-et (0600), klónozza a megadott tag-et, elindítja a rendszert és napi mentést ütemez.
- Minden titok `TF_VAR_*` vagy GitHub Secrets; nincs alapértelmezett jelszó.
- CI: minden változásnál `fmt` + `validate`; `plan` csak kézi indításra, valódi titkokkal; `apply` soha.

## Alternatívák

1. **Kézi telepítés** – gyors egyszer, nem reprodukálható, nem dokumentálható.
2. **Ansible** – jó konfigurációkezelésre, de a VM létrehozásához is kellene egy eszköz.
3. **Pulumi** – programozási nyelven írt IaC, de kisebb közösség a Hetzner-providerhez.

## Következmények

- \+ A teljes éles környezet egy `terraform apply`-jal újraépíthető.
- − A state lokális (szakdolgozati keret); csapatmunkához távoli backend kell.
- − A cloud-init csak az első indításkor fut; frissítés a runbook szerint (git pull + compose).

## Ellenőrzés

`terraform.yml` (fmt, validate); a változók validációi (`admin_ip_cidr`, `jwt_secret`, admin jelszó
hossza). Valódi `terraform plan` kimenet nem készült, mert éles Hetzner-fiók nem volt; a terv a
`terraform.yml` kézi indításával (a GitHub Secrets beállítása után) artifactként állítható elő.
