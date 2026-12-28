CLUSTER := smartcampus
CONTEXT := kind-$(CLUSTER)
BACKEND_DIR ?= ../smartcampusbackend
FRONTEND_DIR ?= ../smartcampusfrontend
BACKEND_IMAGE := smartcampus/backend:latest
FRONTEND_IMAGE := smartcampus/frontend:latest

.NOTPARALLEL:
.PHONY: up check infra images secrets deploy port-forward down

up: check infra images deploy

check:
	@test -f "$(BACKEND_DIR)/Dockerfile" || { echo "Backend Dockerfile not found: $(BACKEND_DIR)" >&2; exit 1; }
	@test -f "$(FRONTEND_DIR)/Dockerfile" || { echo "Frontend Dockerfile not found: $(FRONTEND_DIR)" >&2; exit 1; }
	KUBE_CONTEXT=$(CONTEXT) ./scripts/secrets.sh --check

infra:
	terraform -chdir=terraform init
	terraform -chdir=terraform apply

images:
	docker build -t $(BACKEND_IMAGE) "$(BACKEND_DIR)"
	docker build -t $(FRONTEND_IMAGE) "$(FRONTEND_DIR)"
	kind load docker-image $(BACKEND_IMAGE) $(FRONTEND_IMAGE) --name $(CLUSTER)

secrets:
	KUBE_CONTEXT=$(CONTEXT) ./scripts/secrets.sh

deploy: secrets
	kubectl --context $(CONTEXT) apply -k k8s/
	KUBE_CONTEXT=$(CONTEXT) python3 scripts/rollouts.py
	kubectl --context $(CONTEXT) -n smartcampus rollout status statefulset/postgres --timeout=180s
	kubectl --context $(CONTEXT) -n smartcampus rollout status deployment/backend --timeout=180s
	kubectl --context $(CONTEXT) -n smartcampus rollout status deployment/frontend --timeout=180s

port-forward:
	@service=$$(kubectl --context $(CONTEXT) -n envoy-gateway-system get service \
	  -l gateway.envoyproxy.io/owning-gateway-namespace=smartcampus,gateway.envoyproxy.io/owning-gateway-name=smartcampus \
	  -o jsonpath='{.items[0].metadata.name}'); \
	  test -n "$$service" || { echo "Gateway service is not ready yet" >&2; exit 1; }; \
	  kubectl --context $(CONTEXT) -n envoy-gateway-system port-forward "service/$$service" 8080:80

down:
	terraform -chdir=terraform destroy
