CLUSTER   := blackjack
NAMESPACE := blackjack
BACKEND   := blackjack-backend:dev
FRONTEND  := blackjack-frontend:dev

.PHONY: up down test k8s k8s-down check-k8s-tools

## Docker Compose: app on http://localhost:8080
up:
	docker compose up --build -d
	@echo "Blackjack is starting on http://localhost:8080"

down:
	docker compose down

## Backend unit + API tests (Testcontainers needs Docker), frontend lint + type-check/build
test:
	cd backend && ./mvnw -B test
	cd frontend && npm ci && npm run lint && npm run build

check-k8s-tools:
	@for tool in docker kind kubectl; do \
		command -v $$tool >/dev/null 2>&1 || { echo "Missing '$$tool'. Install it first (see README)."; exit 1; }; \
	done
	@docker info >/dev/null 2>&1 || { echo "Docker is not running."; exit 1; }

## kind: app on http://localhost:8081
k8s: check-k8s-tools
	@kind get clusters 2>/dev/null | grep -qx $(CLUSTER) || kind create cluster --name $(CLUSTER) --config k8s/kind-config.yaml
	docker build -t $(BACKEND) backend
	docker build -t $(FRONTEND) frontend
	kind load docker-image $(BACKEND) $(FRONTEND) --name $(CLUSTER)
	kubectl --context kind-$(CLUSTER) apply -k k8s/
	kubectl --context kind-$(CLUSTER) -n $(NAMESPACE) rollout restart deployment/backend deployment/frontend
	kubectl --context kind-$(CLUSTER) -n $(NAMESPACE) rollout status deployment/postgres --timeout=180s
	kubectl --context kind-$(CLUSTER) -n $(NAMESPACE) rollout status deployment/backend --timeout=300s
	kubectl --context kind-$(CLUSTER) -n $(NAMESPACE) rollout status deployment/frontend --timeout=120s
	@echo "Blackjack is running on http://localhost:8081"

k8s-down:
	kind delete cluster --name $(CLUSTER)
