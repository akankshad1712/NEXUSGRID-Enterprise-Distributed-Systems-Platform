# Data Flow — NEXUSGRID

## Request flow (synchronous)

```
Client
  │ Authorization: Bearer JWT, Idempotency-Key, X-Correlation-Id (optional)
  ▼
API Gateway :8080
  │ 1. validate JWT (issuer: keycloak realm nexusgrid)
  │ 2. inject/propagate X-Correlation-Id
  │ 3. apply Resilience4j circuit breaker + time limiter per route
  │ 4. Redis token-bucket rate limiting on /api/orders
  ▼
Service (order :8081 / inventory :8082 / payment :8083)
  │ 5. re-validate JWT, map realm roles → ROLE_*
  │ 6. @PreAuthorize method guard
  │ 7. bean validation on DTOs
  ▼
PostgreSQL (orders_db / inventory_db / payments_db)
  │ 8. Hikari pool → Hibernate → Flyway-validated schema
```

## Event flow (asynchronous, saga)

```
order-service TX
  ├── INSERT orders            (status=CONFIRMING_INVENTORY)
  └── INSERT outbox_events      (ORDER_CREATED payload)   ← same commit
            │
            ▼  OutboxPublisher @500ms  → Kafka nexusgrid.order.created (key=orderId)
            ▼
inventory-service consumer (group inventory-service-saga)
  ├── reservation guard: unique(order_id) in inventory_reservations → skip duplicates
  ├── SELECT … FOR UPDATE product_inventory row
  ├── domain reserve(qty) or InsufficientStockException
  ├── INSERT inventory_reservations (RESERVED|FAILED)
  └── publish nexusgrid.inventory.reserved | .reserve-failed
            │
            ▼
order-service saga consumer (group order-service-saga)
  ├── RESERVED   → status CONFIRMING_PAYMENT → outbox → nexusgrid.payment.request
  └── RESERVE_FAILED → status CANCELLED (reason) → outbox → nexusgrid.order.cancelled
            │                                              │
            ▼                                              ▼
payment-service consumer                     inventory-service consumer
  ├── payment guard: unique(order_id)          └── release reserved qty (compensation)
  ├── simulate authorization
  └── publish nexusgrid.payment.processed
            │
            ▼
order-service saga consumer
  ├── APPROVED → status CONFIRMED → outbox → nexusgrid.order.confirmed
  └── DECLINED → status CANCELLED → outbox → nexusgrid.order.cancelled → release stock
            │
            ▼
notification-service consumer → emit ORDER_CONFIRMED / ORDER_CANCELLED notification
```

## Read/caching flow (inventory)

```
GET /api/inventory/{sku}
  → @Cacheable("inventory", key=sku)   (Redis, TTL 60 s)
  → miss → PostgreSQL read → cache fill
mutations (adjust/seed/reserve/release/commit)
  → @CacheEvict("inventory", key=sku) → next read refetches durable state
```

## Observability flow

```
services ── /actuator/prometheus ──▶ Prometheus (15 s) ──▶ alert_rules.yml ──▶ alerts
services ── OTLP /4318 ──▶ Jaeger collector ──▶ trace UI (traceId correlated with logs)
gateway X-Correlation-Id + MDC traceId/spanId ──▶ structured JSON logs (per-service pattern)
```

## Delivery guarantees

| Concern | Guarantee | Mechanism |
|---|---|---|
| HTTP duplicate order creation | exactly-once business effect | unique `idempotency_key` + replay return |
| Event emission after commit | at-least-once | transactional outbox |
| Duplicate event consumption | idempotent effect | unique consumer-side guards (`order_id`) |
| Failed event consumption | retry then dead-letter | exponential backoff (1→2→4→8 s) + DLQ topics |
| Stock overselling | impossible | row-level pessimistic lock + reserved/available split |
