# SmartCampus local deployment

The Makefile provisions a kind cluster with Terraform, builds the backend and
frontend images, loads them into kind, creates Secrets and deploys the manifests
with Kustomize. Docker, Terraform, kind, kubectl, Python 3 and make are required.

## Setup

1. Start Docker. By default, the application repositories are expected at
   `../smartcampusbackend` and `../smartcampusfrontend`. Override their paths
   with `BACKEND_DIR` and `FRONTEND_DIR` if needed.
2. Copy `.env.example` to `.env` and fill in every value. `POSTGRES_PASSWORD`
   and `DB_PASSWORD` must match. `.env` is a shell file; quote values when needed.
3. Run `make up`. Terraform asks for approval before creating the cluster and
   Envoy Gateway. The script applies Secrets before `kubectl apply -k k8s/`.
   Wait for the deployments and PostgreSQL StatefulSet to become ready.

The kind provider cannot import an existing cluster. If a `smartcampus` cluster
already exists outside this Terraform state, remove it once with
`kind delete cluster --name smartcampus` before `make up`. This deletes that
cluster and its data. Review the Terraform plan before approving changes.

## Commands

- `make up`: check configuration, provision the platform, build and load
  images, apply Secrets and manifests, and wait for the workloads.
- `make infra`: initialize and apply Terraform.
- `make images`: build and load the images into an existing cluster.
- `make secrets`: validate `.env` and apply the namespace and Secrets.
- `make deploy`: apply Secrets and Kustomize resources, then wait for workloads.
  Run `make images` first when images have changed.
- `make port-forward`: forward the Envoy Gateway service to port 8080; visit
  `http://localhost:8080`. Run it after the Gateway service has been created.
- `make down`: destroy the Terraform-managed cluster and add-ons, including all
  application resources and PostgreSQL data.

For example, use `make up BACKEND_DIR=/path/to/backend FRONTEND_DIR=/path/to/frontend`
when the repositories are elsewhere. Repeated runs update the same resources;
workloads roll out only when their image, ConfigMap or Secret inputs change.
Changing a PostgreSQL Secret does not change a password already stored in the
database; update the database password separately or recreate its data.

The frontend's `AUTH_URL` in `k8s/frontend/configmap.yaml` must match the public
address used in the browser so authentication redirects return to the app.

Secret templates are deliberately outside the Kustomize resource list, so
`kubectl apply -k k8s/` cannot overwrite real values with placeholders. The
Secret script reads `.env`, validates all template variables, and sends the
rendered Secrets to kubectl without writing them to disk. Do not commit `.env`
or Terraform state; the state contains cluster credentials.

The new Gateway API manifests do not remove an Ingress already in a running
cluster. Once Gateway routing works, remove the old route with
`kubectl --context kind-smartcampus -n smartcampus delete ingress smartcampus-ingress --ignore-not-found`.
This deletes only that Ingress.
