################################################################################
#  Provider konfiguráció
#  Kiemelve a main.tf-ből, hogy a multi-provider esetek és a provider verzió-
#  bumpolás külön fájlban követhető legyen (Terraform best practice).
################################################################################

terraform {
  required_version = ">= 1.5.0"

  required_providers {
    hcloud = {
      source  = "hetznercloud/hcloud"
      version = "~> 1.45"
    }
  }

  # State backend megjegyzés:
  #   Production: S3 / GCS / Terraform Cloud backend érdemes.
  #   Szakdolgozati POC: lokális state (alapértelmezett), .gitignore-ban.
  # backend "s3" {
  #   bucket = "parcelapi-tfstate"
  #   key    = "prod/terraform.tfstate"
  #   region = "eu-central-1"
  # }
}

provider "hcloud" {
  token = var.hcloud_token
}
