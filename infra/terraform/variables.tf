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
  description = "Az admin SSH-elérés engedélyezett IP cím vagy CIDR. Production-ben szűkítsd!"
  type        = string
  default     = "0.0.0.0/0"
}

variable "db_password" {
  description = "PostgreSQL adatbázis jelszó (parcel_user)."
  type        = string
  sensitive   = true
}

variable "jwt_secret" {
  description = "JWT aláíró kulcs, minimum 32 byte hosszúságú string."
  type        = string
  sensitive   = true

  validation {
    condition     = length(var.jwt_secret) >= 32
    error_message = "A JWT secret legalább 32 karakter hosszú kell legyen (HMAC-SHA256 igénye)."
  }
}

variable "admin_password" {
  description = "Az ADMIN demo felhasználó jelszava."
  type        = string
  sensitive   = true
  default     = "adminpass"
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
