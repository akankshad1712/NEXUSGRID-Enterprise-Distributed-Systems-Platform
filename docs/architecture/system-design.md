# System Design — NEXUSGRID

## Boundaries & deployables

| Service | Port | Owns | Persistence |
|---|---|---|---|
| api-gateway | 8080 | edge auth, routing, resilience, rate limiting, correlation | none (Redis for rate limiting) |
| order-service | 8081 | order aggregate, saga state machine, transactional outbox | PostgreSQL `orders_db` (orders, outbox_events) |
| inventory-service | 8082 | stock, reservations, cache-aside reads | PostgreSQL `inventory_db` (product_inventory, inventory_reservations) + Redis |
| payment-service | 8083 | simulated authorizations | PostgreSQL `payments_db` (payment_records) |
| notification-service | 8084 | customer notifications | bounded in-memory ledger + metrics |
| libraries/common-events | — | shared Kafka event records + topic registry | — |

Layering inside every service: `api` (controllers/DTOs/advice) → `application` (use cases,
Kafka consumers, publisher) → `domain` (entities + invariants) → `infrastructure`
(Spring Data repositories) → `config` (security, Kafka, Jackson). Cross-service calls are
avoided by design: collaboration happens over Kafka.

## Consistency model

Cross-service workflows run as a **saga** (see ADR-0003): local transactions commit inside each
service; compensating actions reverse inventory reservations on cancellation; payments are
simulated authorizations, so reversal is a decline path rather than a refund. No XA anywhere.

## Delivery semantics

Kafka is consumed as **at-least-once** (ADR-0004). Producers are idempotent with `acks=all`;
events carry stable `eventId`s and `orderId` keys for partition ordering per aggregate. The
`outbox_events` row and the business write share one local transaction (ADR-0002), and every
consumer applies a uniqueness guard or a state-machine guard so replays are inert.

## Reliability posture

Explicit connect/read timeouts; bounded retries with exponential backoff and jitter on safe
operations only; circuit breakers shield every gateway route with structured 503 fallbacks;
bulkheads cap concurrent outbound calls; Kafka consumer errors retry 1→2→4→8 s then dead-letter.

## Scalability posture

Stateless replicas scale horizontally (HPA on order/inventory in Kubernetes); topics are
partitioned by aggregate key; Hikari pools and `MAX_POLL_RECORDS` are tuned in configuration;
list endpoints paginate; Redis absorbs hot inventory reads with mutation-time eviction.
Partition counts (3) and consumer concurrency (3) are documented starting points — benchmark
before changing them (docs/benchmarks).

## Security posture

OIDC/OAuth2 with Keycloak realm `nexusgrid`; least-privilege RBAC per endpoint
(docs/architecture/security.md matrix); stateless JWT resource servers; template-only secrets;
dependency/image scanning gates in CI. Local Compose credentials are development-only.

## Observability posture

Prometheus metrics (custom `nexusgrid_*` counters/gauges + HTTP/JVM histograms), provisioned
Grafana dashboards, Jaeger via OTLP with traceId/spanId mirrored into structured JSON logs,
readiness/liveness/startup probes, alert rules for saturation/errors/backlog, and runbooks
for every failure class (docs/runbooks).
