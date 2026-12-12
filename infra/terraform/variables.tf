################################################################################
#  Bemeneti változók — TF_VAR_<név> környezeti változókból olvassuk
################################################################################

variable "hcloud_token" {
  description = "Hetzner Cloud API token (TF_VAR_hcloud_token-ből)."
  type        = string
  sensitive   = true
}

variable "ssh_public_key" {
  description = "A fejlesztő publikus SSH kulcsa, amit az adminisztrátor VM-hez használ."
  type        = string
}

variable "admin_ip_cidr" {
  description = "Az SSH-elérés engedélyezett IP címe CIDR formában (pl. 203.0.113.10/32). Kötelező megadni."
  type        = string

  validation {
    condition     = can(cidrhost(var.admin_ip_cidr, 0)) && var.admin_ip_cidr != "0.0.0.0/0"
    error_message = "Adj meg érvényes, szűk CIDR-t (pl. a saját IP-d /32-vel); a 0.0.0.0/0 nem engedélyezett."
  }
}

variable "db_password" {
  description = "PostgreSQL adatbázis jelszó (parcel_user)."
  type        = string
  sensitive   = true
}

variable "jwt_secret" {
  description = "JWT aláíró kulcs, legalább 32 karakter (pl. openssl rand -base64 48)."
  type        = string
  sensitive   = true

  validation {
    condition     = length(var.jwt_secret) >= 32
    error_message = "A JWT secret legalább 32 karakter hosszú kell legyen (HMAC-SHA256 igénye)."
  }
}

variable "bootstrap_admin_username" {
  description = "Az első adminisztrátor felhasználóneve (csak üres adatbázisnál jön létre)."
  type        = string
  default     = "admin"
}

variable "bootstrap_admin_password" {
  description = "Az első adminisztrátor jelszava. Nincs alapértéke; legalább 12 karakter."
  type        = string
  sensitive   = true

  validation {
    condition     = length(var.bootstrap_admin_password) >= 12
    error_message = "Az admin jelszó legalább 12 karakter legyen."
  }
}

variable "repository_url" {
  description = "A telepítendő git repó."
  type        = string
  default     = "https://github.com/SkultetiBalint/ParcelAPIs.git"
}

variable "repository_ref" {
  description = "A telepítendő ág vagy tag (élesben ajánlott egy kiadási tag, pl. v1.0.0)."
  type        = string
  default     = "main"
}

variable "domain_name" {
  description = "Az alkalmazás publikus domainje (pl. parcelapi.example.hu)."
  type        = string
}

variable "environment" {
  description = "Környezet neve (dev/staging/prod)."
  type        = string
  default     = "prod"
}

variable "server_type" {
  description = "Hetzner VM típus. CPX11 = 2 vCPU / 2GB RAM, ~5 EUR/hó."
  type        = string
  default     = "cpx11"
}

variable "hcloud_location" {
  description = "Hetzner adatközpont. fsn1 = Falkenstein (DE), nbg1 = Nürnberg (DE)."
  type        = string
  default     = "fsn1"
}
