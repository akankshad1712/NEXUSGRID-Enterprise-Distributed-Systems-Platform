# Reliability Engineering — NEXUSGRID

## 1. Transactional outbox (order-service)

**Problem.** Committing a database transaction and publishing to Kafka are two systems;
doing them inline can lose events (commit succeeds, broker publish fails) or emit ghosts
(publish succeeds, commit rolls back).

**Implementation.**
- `orders` and `outbox_events` rows are written inside one `@Transactional` method
  (`OrderService.createOrder`).
- `OutboxPublisher` (`@Scheduled(fixedDelay=500ms)`) drains up to 100 unpublished rows,
  sends with `KafkaTemplate.send(...).get()` (ack=all, idempotent producer), then marks the
  row published in the same scheduling transaction.
- Crash between send and mark-published ⇒ row stays unpublished ⇒ resend on restart.
  Consumers therefore treat delivery as at-least-once.
- Failures increment `attempts` and record `last_error`; rows with `attempts >= 10` are
  quarantined (poison-pill guard) and surface via `nexusgrid_outbox_pending` gauge and the
  `OutboxBacklogHigh` / `OutboxPublisherStuck` alerts.

**Verified by:** `OutboxPublisherTest` (success marks published; Kafka failure increments
attempts without publishing; empty backlog is a no-op) and chaos scenario 1 (drain on
broker recovery).

## 2. Idempotency (three layers)

| Layer | Guard | Verified by |
|---|---|---|
| API create order | unique `orders.idempotency_key`, replay → 200 with `replayed=true` | `OrderServiceTest`, k6 `idempotency-replay.js` |
| Inventory reservation | unique `inventory_reservations.order_id` skip | domain tests + code path |
| Payment authorization | unique `payment_records.order_id` replay return | `PaymentRecordTest`-adjacent service guard |

## 3. Saga orchestration & compensation

State machine (`OrderStatus`): `PENDING → CONFIRMING_INVENTORY → CONFIRMING_PAYMENT →
CONFIRMED`, with `CANCELLED` from either intermediate state. Transitions are guarded —
duplicate events or illegal transitions throw `IllegalStateException` and are therefore
inert (idempotent consumers). Compensation path: cancellation publishes
`nexusgrid.order.cancelled`; inventory-service consumer releases the reserved quantity,
restoring net-available stock. Payment declines carry a reason persisted on the order
(`cancellation_reason`) and surfaced through the API/console.

## 4. Concurrency & overselling prevention

Inventory keeps `available` (physical) and `reserved` (committed) columns; sellable stock is
`available − reserved`. Reservation runs under `SELECT … FOR UPDATE` (`@Lock(PESSIMISTIC_WRITE)`),
serializing concurrent reservers on the row; the domain method re-validates the invariant and
throws `InsufficientStockException` (HTTP 409 with requested/available details). Entities
additionally carry `@Version` optimistic guards for ordinary updates.

## 5. Resilience catalogue

| Mechanism | Where | Configuration |
|---|---|---|
| Circuit breaker | gateway routes (order/inventory/payment/notification) + order-service clients | slidingWindow 10, failureRate 50%, open 10–15 s, half-open 3 probes |
| Retry | gateway→services (3 × 500 ms exponential) | resilience4j.retry instances |
| Time limiter | order 5 s · inventory 3 s · payment 10 s | resilience4j.timelimiter |
| Bulkhead | order-service outbound calls | max 20 concurrent, 100 ms wait |
| Kafka consumer retry | all consumers | backoff 1→2→4→8 s (4 retries) then DLQ |
| Graceful degradation | gateway `/fallback/*` | structured 503 JSON, no stack traces |
| Rate limiting | `/api/orders` route | Redis token bucket: 50 rps refill, 100 burst |

## 6. Recovery procedures

- Outbox backlog: see `docs/runbooks/outbox-stuck.md`.
- Poison messages: see `docs/runbooks/kafka-dlq.md`.
- Service unavailability: see `docs/runbooks/service-unavailable.md`.
- Database failover/replication drill: see `docs/runbooks/postgresql-replication.md`.

## 7. Monitoring & alerting

Custom Prometheus meters: `nexusgrid_orders_created_total`, `nexusgrid_orders_cancelled_total`,
`nexusgrid_outbox_pending`, `nexusgrid_inventory_reservations_{success,failed}_total`,
`nexusgrid_payments_{approved,declined}_total`, `nexusgrid_notifications_sent_total` — plus
standard JVM/HTTP histograms with p95 percentiles. Alert rules cover service down, 5xx rate,
p95 latency, outbox backlog, reservation/payment failure ratios and JVM heap. Grafana ships a
provisioned overview dashboard wired to Prometheus (exemplar links to Jaeger).
