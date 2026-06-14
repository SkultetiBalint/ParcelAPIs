################################################################################
#  Kimenetek — `terraform output` után érhetők el
################################################################################

output "server_ip" {
  description = "A VM publikus IPv4 címe."
  value       = hcloud_server.app.ipv4_address
}

output "ssh_command" {
  description = "Készen kapható SSH parancs a deploy-tal."
  value       = "ssh root@${hcloud_server.app.ipv4_address}"
}

output "app_url" {
  description = "Az alkalmazás publikus URL-je (HTTPS, Caddy LE-vel)."
  value       = "https://${var.domain_name}"
}

output "smoke_endpoint" {
  description = "Smoke teszt endpoint."
  value       = "https://${var.domain_name}/actuator/health"
}
