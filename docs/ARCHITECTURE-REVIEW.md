# Architecture Review — baseline → enterprise platform

## Baseline findings (pre-implementation audit)

1. **Build:** parent POM targeted JDK 21 while toolchains here run newer LTS releases;
   inventory/payment/notification POMs were missing validation/security/test dependencies;
   the notification Dockerfile lived under `src/`.
2. **Order service:** persisted orders with idempotency-key uniqueness (kept — good bones),
   but no application layer, no saga lifecycle, no outbox, no security wiring, and a
   minimal exception handler.
3. **Inventory service:** in-memory `ConcurrentHashMap` stock — no durability, no
   reservation semantics, overselling possible under concurrent adjustment.
4. **Payment service:** in-memory map keyed by header only; no durable payments, no saga
   integration.
5. **Notification service:** single health-summary stub; no Kafka consumers.
6. **Gateway:** routes for three services only; no security, rate limiting, resilience or
   correlation propagation; missing notification route.
7. **Contracts:** a single `OrderCreatedEvent` record; no topic registry, no
   inventory/payment/notification events.
8. **Data:** Flyway created only metadata tables (orders table existed for order-service);
   inventory/payment schemas absent; no outbox schema.
9. **Observability:** Prometheus scraped four jobs; Grafana datasource provisioning only;
   no dashboards, alerts, tracing or structured logging.
10. **Ops:** compose lacked Keycloak/Jaeger/volumes/health gates for most services;
    Kubernetes manifests lacked ConfigMap/Secret references, probes on several services and
    HPA for inventory; Helm/Terraform were entirely absent; CI only ran `mvn verify`.

## Changes applied (preserving all functioning behavior)

- Kept: multi-module layout, five service boundaries, order idempotency approach (extended,
  not replaced), Dockerfile multi-stage pattern, compose infra services, k6 script,
  existing tests (extended), all existing docs.
- Added: application-layered services (api/application/domain/infrastructure/config),
  saga state machine with compensation, transactional outbox with publisher + poison guard,
  Kafka topic registry + retry/DLQ wiring, pessimistic inventory reservation with
  reservation ledger, durable payment simulator, notification consumers, complete Flyway
  schemas with indexes/seed data, per-service security configs with RBAC, gateway JWT +
  circuit breakers + Redis rate limiting + correlation filter + fallback controller,
  Keycloak realm export, Prometheus alert rules, Grafana dashboard provisioning, Jaeger +
  OTLP tracing in order-service, JSON logging patterns, health-gated compose with volumes,
  hardened Kubernetes manifests (+ConfigMap/Secret/HPA/ingress), Helm chart, Terraform
  example, expanded CI (analysis, dependency & image scanning, k8s validation) + release
  workflow, k6 replay-storm script, Toxiproxy chaos suite, full documentation set, and the
  Next.js operations console.

## Residual risks / follow-ups

1. Saga timeout sweeper for orders stuck in intermediate states (documented gap).
2. Notification delivery outbox for real providers.
3. Testcontainers-based integration tests for Kafka+Postgres combos (POMs prepared;
  suites to be authored when CI runners with Docker-in-Docker are available).
4. Frontend build is verified locally (`npm run build`) but not yet a CI job.
5. Live consumer-lag + circuit-breaker panels still render sample values until dedicated
  exposition endpoints are added.
