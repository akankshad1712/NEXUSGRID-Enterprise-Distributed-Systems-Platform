# Deployment Guide — NEXUSGRID

## Local (Docker Compose) — primary demo path

```bash
cp .env.example .env      # rotate all values
docker compose -f infrastructure/docker/docker-compose.yml up --build
docker compose -f infrastructure/docker/docker-compose.yml ps       # health snapshot
docker compose -f infrastructure/docker/docker-compose.yml logs -f order-service
```

All application services depend on healthy Postgres/Kafka/Redis (compose health gates),
run Flyway on boot, then expose readiness. Chaos tools are behind the `chaos` profile:

```bash
docker compose -f infrastructure/docker/docker-compose.yml --profile chaos up -d toxiproxy
```

## Bare-metal / IDE

1. Start infra only: `docker compose up -d order-db inventory-db payment-db kafka redis keycloak`.
2. Run services from your IDE with the default (local) profile — datasource defaults point
   at the Compose-exposed ports 5433/5434/5435, Kafka at `localhost:9092`,
   Keycloak issuer `http://localhost:8180/realms/nexusgrid`.

## Kubernetes

```bash
kubectl apply -f infrastructure/kubernetes/namespace.yaml
kubectl apply -f infrastructure/kubernetes/configmap.yaml
kubectl apply -f infrastructure/kubernetes/secret.example.yaml   # replace with real values
kubectl apply -f infrastructure/kubernetes/order-service.yaml \
                -f infrastructure/kubernetes/inventory-service.yaml \
                -f infrastructure/kubernetes/payment-service.yaml \
                -f infrastructure/kubernetes/notification-service.yaml \
                -f infrastructure/kubernetes/api-gateway.yaml \
                -f infrastructure/kubernetes/order-hpa.yaml
```

Expectations baked into the manifests: resource requests/limits, readiness/liveness (+
startup probe on order-service), env-injected config, secret references (never inline),
HPA (CPU/memory targets) for order and inventory, and an nginx Ingress to the gateway.
CI additionally validates every manifest with kubeconform and renders the Helm chart.

## Helm

```bash
helm template nexusgrid infrastructure/helm > /tmp/rendered.yaml   # what CI validates
helm upgrade --install nexusgrid infrastructure/helm -n nexusgrid --create-namespace
```

## Terraform (cluster provisioning example)

`infrastructure/terraform/main.tf` provisions an EKS node group sized for this workload.
Review VPC/subnet inputs for your account before `terraform apply` — see file comments.

## CI/CD

`.github/workflows/ci.yml`: build+test → PMD/SpotBugs → OWASP Dependency-Check → image
builds + Trivy scans (main) → kubeconform/Helm validation.
`.github/workflows/release.yml`: attaches built JARs to `v*` GitHub releases.

## Infrastructure prerequisites for Kubernetes/Helm

The shipped manifests and the Helm chart deploy the five **application** services only.
They assume the surrounding platform services already exist (in-namespace or via operator)
and are addressable by the names referenced in `nexusgrid-config`:

- `kafka:9092`
- `redis:6379`
- `keycloak:8080` (realm `nexusgrid`; import
  `infrastructure/keycloak/nexusgrid-realm.json`)
- `order-db` / `inventory-db` / `payment-db` (PostgreSQL 16; credentials from the Secret)
- `jaeger-collector:4318` for OTLP trace export

Provision these with Strimzi (Kafka), Bitnami charts (Redis/PostgreSQL/Keycloak) or your
platform's equivalents before `kubectl apply` / `helm install`. Compose remains the
self-contained local environment and needs no external dependencies.
