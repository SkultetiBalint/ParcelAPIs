################################################################################
#  ParcelAPI — Terraform main config
#  Hetzner Cloud CPX11 VM provisionálás Docker compose alapú deployhoz.
#  A háttér-döntéseket az ADR-0004 és ADR-0005 dokumentálja.
#  A provider konfig külön a providers.tf-ben.
################################################################################

# -----------------------------------------------------------------------------
# SSH kulcs feltöltése (ha még nincs)
# -----------------------------------------------------------------------------
resource "hcloud_ssh_key" "admin" {
  name       = "parcelapi-admin"
  public_key = var.ssh_public_key
}

# -----------------------------------------------------------------------------
# Tűzfal — csak HTTP, HTTPS (és HTTP/3) mindenkinek, SSH csak az admin IP-ről
# -----------------------------------------------------------------------------
resource "hcloud_firewall" "app_fw" {
  name = "parcelapi-firewall"

  rule {
    direction  = "in"
    protocol   = "tcp"
    port       = "22"
    source_ips = [var.admin_ip_cidr]
  }

  rule {
    direction  = "in"
    protocol   = "tcp"
    port       = "80"
    source_ips = ["0.0.0.0/0", "::/0"]
  }

  rule {
    direction  = "in"
    protocol   = "tcp"
    port       = "443"
    source_ips = ["0.0.0.0/0", "::/0"]
  }

  rule {
    direction  = "in"
    protocol   = "udp"
    port       = "443"
    source_ips = ["0.0.0.0/0", "::/0"]
  }
}

# -----------------------------------------------------------------------------
# A VM
# -----------------------------------------------------------------------------
resource "hcloud_server" "app" {
  name        = "parcelapi-${var.environment}"
  server_type = var.server_type
  image       = "ubuntu-24.04"
  location    = var.hcloud_location
  ssh_keys    = [hcloud_ssh_key.admin.id]

  firewall_ids = [hcloud_firewall.app_fw.id]

  user_data = templatefile("${path.module}/cloud-init.yaml", {
    db_password              = var.db_password
    jwt_secret               = var.jwt_secret
    bootstrap_admin_username = var.bootstrap_admin_username
    bootstrap_admin_password = var.bootstrap_admin_password
    domain_name              = var.domain_name
    repository_url           = var.repository_url
    repository_ref           = var.repository_ref
  })

  labels = {
    project     = "parcelapi"
    environment = var.environment
    managed_by  = "terraform"
  }
}
