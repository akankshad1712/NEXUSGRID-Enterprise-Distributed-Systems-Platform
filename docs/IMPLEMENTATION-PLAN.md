# NEXUSGRID — Implementation Plan

Phased plan used to drive this repository from baseline to full platform. Each phase gates
on: code written → `mvn verify` green → status updated in IMPLEMENTATION-STATUS.md.

| Phase | Scope | Exit criteria |
|---|---|---|
| 1 | Repository audit & build correction (root/child POMs, JDK alignment, module wiring) | full reactor compiles |
| 2 | Order Service completion (layered architecture, exception handling, security, Kafka config, Flyway) | order module builds + unit tests pass |
| 3 | Inventory Service (durable schema, pessimistic reservation, Redis cache-aside, Kafka saga consumer) | inventory module builds + domain tests pass |
| 4 | Payment Service (durable payments, idempotent simulate, Kafka payment consumer) | payment module builds + tests pass |
| 5 | Notification Service (confirm/cancel consumers, buffered emission, stats API) | notification module builds + tests pass |
| 6 | API Gateway (routes to all services, JWT, circuit breakers, rate limiting, CORS, correlation IDs, fallbacks) | gateway module builds; fallback endpoints present |
| 7 | Database design & migrations (orders/outbox/inventory/payments + indexes + seed) | Flyway migrations align with entities (`ddl-auto: validate`) |
| 8 | Kafka + transactional outbox (topics, retry/DLQ config, publisher, crash-safety) | publisher unit tests cover success/failure/no-op |
| 9 | Saga orchestration & idempotency (state machine + guards on every consumer) | saga transition tests pass |
| 10 | Reliability & resilience (Resilience4j CB/retry/timeout/bulkhead, fallbacks) | configs present per service + chaos procedures documented |
| 11 | Security & authentication (Keycloak realm, resource servers, RBAC, secret templates) | realm import + per-endpoint role matrices in docs/API.md |
| 12 | Observability (Prometheus scrape + alerts, Grafana provisioning, Jaeger OTLP, JSON logs) | dashboards/alert files exist; tracing wired in order-service |
| 13 | Next.js console (20 screens, live-API + labelled demo fallback, responsive, themes) | `npm run build` succeeds |
| 14 | Docker/K8s/Helm/Terraform/CI-CD (health-gated compose, manifests, chart, pipelines) | manifests validated by kubeconform job design |
| 15 | Testing & QA (unit suites, k6 scripts, chaos suite, result templates) | `mvn verify` green; suites executable from clean checkout |
| 16 | Documentation & release prep (README, architecture set, ADRs, runbooks, benchmarks, API, status ledger) | docs map complete; status reflects verified reality only |
