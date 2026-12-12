################################################################################
#  Kimenetek — `terraform output` után érhetők el
################################################################################

output "server_ip" {
  description = "A VM publikus IPv4 címe."
  value       = hcloud_server.app.ipv4_address
}

output "ssh_command" {
  description = "SSH parancs az üzemeltetéshez (csak az admin_ip_cidr címről működik)."
  value       = "ssh root@${hcloud_server.app.ipv4_address}"
}

output "app_url" {
  description = "Az alkalmazás publikus URL-je (HTTPS, Caddy LE-vel)."
  value       = "https://${var.domain_name}"
}

output "smoke_endpoint" {
  description = "Füstteszt végpont (publikus, bejelentkezés nélkül)."
  value       = "https://${var.domain_name}/gateway-api/v1/public/stats/active-apm-count"
}
