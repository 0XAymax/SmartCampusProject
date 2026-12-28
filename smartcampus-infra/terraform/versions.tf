terraform {
  required_version = ">= 1.10, < 2.0"

  required_providers {
    kind = {
      source  = "tehcyx/kind"
      version = "= 0.13.0"
    }
    helm = {
      source  = "hashicorp/helm"
      version = "= 3.3.0"
    }
  }
}

provider "helm" {
  kubernetes = {
    host                   = kind_cluster.smartcampus.endpoint
    client_certificate     = kind_cluster.smartcampus.client_certificate
    client_key             = kind_cluster.smartcampus.client_key
    cluster_ca_certificate = kind_cluster.smartcampus.cluster_ca_certificate
  }
}
