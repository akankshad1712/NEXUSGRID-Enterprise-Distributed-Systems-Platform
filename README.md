# NEXUSGRID — Enterprise Distributed Systems Reliability & Scalability Platform

**Owner / Developer:** Akanksha Deshmukh — akankshadeshmukh308@gmail.com
**Stack:** Java 21 · Spring Boot 3.4 · Spring Cloud Gateway · Apache Kafka · PostgreSQL · Redis · Keycloak · Next.js 14 · Docker · Kubernetes · GitHub Actions

NEXUSGRID is an executable distributed-systems reference platform: five Spring Boot services
collaborating over Kafka with a transactional outbox, a compensating order Saga, idempotent
consumers, circuit breakers, Redis caching, OAuth2/OIDC security and a full observability
stack — plus a premium Next.js operations console. It is designed to demonstrate, end to end,
the engineering capabilities of a distributed-systems backend role: reliability, scalability,
high availability, fault tolerance, event-driven architecture, observability and
infrastructure automation.

> Engineering honesty: every claim in this README is backed by code and automated tests in
> this repository. Items that require external execution (k6 runs, Toxiproxy drills,
> PostgreSQL replication failover) ship with ready-to-run procedures and result templates
> under `docs/benchmarks/`; run them yourself and paste measured numbers — they are not
> pre-filled.

---

## Architecture at a glance

```
Client ──▶ API Gateway (JWT, rate limit, circuit breakers, correlation IDs)
             │
             ├──▶ Order Service      [PostgreSQL orders_db]  ── transactional outbox ──┐
             ├──▶ Inventory Service  [PostgreSQL inventory_db] ◀── Kafka consumer      │ Kafka
             ├──▶ Payment Service    [PostgreSQL payments_db] ◀── Kafka consumer      │ topics
             └──▶ Notification Service (Kafka consumer)                              ◀┘
Supporting: Redis (cache + rate limiter) · Keycloak (OIDC) · Prometheus/Grafana/Jaeger
```

**Order saga (choreography with compensation):**
`Order PENDING → CONFIRMING_INVENTORY` → Kafka `order.created` → inventory reserves stock
(pessimistic row lock) → `inventory.reserved` / `inventory.reserve-failed` → payment
authorization (simulated) → `payment.processed` → order `CONFIRMED` / `CANCELLED`.
Cancellation publishes `order.cancelled`, which releases the reserved stock (compensation)
and emits a customer notification.

## Repository layout

```
apps/                 order, inventory, payment, notification, api-gateway services
libraries/            common-events — shared Kafka event contracts + topic registry
frontend/             Next.js 14 enterprise operations console (20 screens)
infrastructure/       docker-compose, keycloak realm, prometheus, grafana, kubernetes, helm, terraform
testing/              k6 load tests + chaos/fault-injection suite (Toxiproxy)
docs/                 architecture, ADRs, runbooks, benchmarks, deployment, API reference
.github/workflows/    CI (build/test, static analysis, dependency & image scanning, k8s validation)
```

## Requirements

- JDK 21+ (builds with `--release 21`; also verified with JDK 25 toolchains)
- Maven 3.9+
- Docker Desktop (Compose v2)
- Node 20+ / npm (frontend)

## Quick start (Docker)

```bash
cp .env.example .env                     # change every credential before real use
docker compose -f infrastructure/docker/docker-compose.yml up --build
```

This starts: 3 PostgreSQL databases, Kafka (KRaft), Redis, Keycloak (realm auto-imported),
Prometheus (+ alert rules), Grafana (provisioned dashboards), Jaeger, all five services and
the Next.js console.

| Console | URL |
|---|---|
| Operations console (frontend) | http://localhost:3000 |
| API Gateway | http://localhost:8080 |
| Keycloak (admin/admin123) | http://localhost:8180 |
| Prometheus | http://localhost:9090 |
| Grafana (admin/…) | http://localhost:3001 |
| Jaeger UI | http://localhost:16686 |

Realm users seeded from `infrastructure/keycloak/nexusgrid-realm.json`:
`admin/admin123` (ADMIN), `operator/operator123` (OPERATOR), `customer/customer123` (CUSTOMER).
Local Compose runs with `SECURITY_DISABLED=true` for friction-free demos; flip it to `false`
to enforce JWT end to end.

## Verify the platform works

```bash
# 1. Create an order (idempotent — replay returns the same order with replayed=true)
curl -X POST http://localhost:8080/api/orders \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: demo-001' \
  -d '{"customerId":"customer-1","sku":"SKU-001","quantity":2,"amount":49.99}'

# 2. Inspect the saga outcome
curl http://localhost:8080/api/orders            # list (paginated)
curl http://localhost:8080/api/orders/stats      # lifecycle counters + outbox backlog
curl http://localhost:8082/api/inventory/SKU-001 # reserved/available stock
curl http://localhost:8083/api/payments/stats    # approved / declined counts
curl http://localhost:8084/api/notifications     # emitted notifications

# 3. Outbox durability drill (see testing/chaos/README.md scenario 1)
curl http://localhost:8081/actuator/prometheus | grep outbox
```

## Build & test locally

```bash
mvn clean verify          # compiles all modules + runs unit/context tests
```

Integration style: services run Flyway migrations against PostgreSQL in Docker;
`application.yml` local defaults point at the Compose-exposed database ports (5433/5434/5435),
so `mvn spring-boot:run` after `docker compose up` gives you the full stack on your IDE.

## Frontend

```bash
cd frontend
npm install
npm run dev      # http://localhost:3000 — falls back to clearly-labelled demo data offline
```

## Testing suites

- **Unit/context:** order saga state machine, outbox publisher success/failure paths,
  inventory domain concurrency rules, payment approval heuristics — `mvn verify`.
- **k6 load tests:** `testing/performance/orders.js` (throughput + p95 thresholds) and
  `idempotency-replay.js` (50-VU duplicate storm proving exactly one 201).
- **Fault injection:** Toxiproxy scenarios for Kafka outage (outbox drains on recovery),
  downstream outage (gateway circuit-breaker fallbacks) and latency injection (time limiter)
  — procedures in `testing/chaos/README.md`.

## Security posture

- OAuth2 resource servers on every service; JWT realm roles → `ROLE_ADMIN/OPERATOR/CUSTOMER`.
- Method-level RBAC (`@PreAuthorize`) on all mutating endpoints.
- No committed secrets: `.env.example`, `secret.example.yaml` templates only.
- CI: OWASP Dependency-Check + Trivy image/config scans (report gates).
- Audit surface: structured JSON logs with trace IDs + idempotency replays recorded per request.

## Documentation map

| Document | Purpose |
|---|---|
| `docs/architecture/system-design.md` | Service boundaries, data ownership, layering |
| `docs/architecture/data-flow.md` | Request/event paths, sequence diagrams |
| `docs/architecture/reliability.md` | Outbox, saga, idempotency, resilience catalogue |
| `docs/architecture/security.md` | Realm, RBAC matrix, secret handling |
| `docs/adr/` | Architecture decision records (trade-offs included) |
| `docs/runbooks/` | Outbox backlog, Kafka DLQ, service-down, PostgreSQL replication |
| `docs/benchmarks/` | k6 + fault-injection result templates and method |
| `docs/deployment/` | Compose/Kubernetes/Helm/Terraform operations |
| `docs/API.md` | Full endpoint reference with examples |
| `docs/IMPLEMENTATION-STATUS.md` | Verified-status ledger of every capability |

## Honest limitations

- Payment authorization is a simulator with deterministic decline heuristics (for
  demonstrating saga compensation), not a PSP integration.
- Notification delivery is durable-log + in-memory buffer; a production build would add a
  provider outbox (email/SMS).
- Consumer-lag and per-circuit-breaker live panels rely on Prometheus exposition that the
  current service endpoints expose partially; screens label unexposed metrics as sample data.
- PostgreSQL replication/failover ships as a documented, scripted drill
  (`docs/runbooks/postgresql-replication.md`) — not enabled in local Compose.
- Kafka runs single-broker KRaft locally; manifests assume a production cluster exists.
