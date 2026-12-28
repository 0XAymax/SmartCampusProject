resource "kind_cluster" "smartcampus" {
  name            = "smartcampus"
  kubeconfig_path = pathexpand("~/.kube/config")
  wait_for_ready  = true

  kind_config {
    kind        = "Cluster"
    api_version = "kind.x-k8s.io/v1alpha4"

    node {
      role = "control-plane"
      extra_port_mappings {
        container_port = 30080 # must match the NodePort
        host_port      = 8080  # what you type on your machine
      }
    }
  }
}

resource "helm_release" "envoy_gateway" {
  name             = "envoy-gateway"
  repository       = "oci://docker.io/envoyproxy"
  chart            = "gateway-helm"
  version          = "v1.10.1"
  namespace        = "envoy-gateway-system"
  create_namespace = true

  depends_on = [kind_cluster.smartcampus]
}
