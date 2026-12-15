# NEXUSGRID — API Reference

Base URL (local): `http://localhost:8080` (API Gateway). Direct service ports:
8081 order · 8082 inventory · 8083 payment · 8084 notification.

Authentication (when `SECURITY_DISABLED=false`): `Authorization: Bearer <JWT>` from
Keycloak realm `nexusgrid`. Roles: `ADMIN`, `OPERATOR`, `CUSTOMER`.

Common headers:
- `Idempotency-Key` (required on POST endpoints): unique client-generated key enabling safe retries.

Error shape (all services):

```json
{ "error": "human-readable reason", "timestamp": "2026-12-15T06:12:33.221Z" }
```

---

## Order Service (`/api/orders`)

| Method | Path | Roles | Description |
|---|---|---|---|
| POST | `/api/orders` | CUSTOMER, OPERATOR, ADMIN | Create order (idempotent by header key) |
| GET | `/api/orders?page=&size=&sort=` | OPERATOR, ADMIN | Paginated order list |
| GET | `/api/orders/{id}` | CUSTOMER, OPERATOR, ADMIN | Fetch one order |
| GET | `/api/orders/customer/{customerId}` | CUSTOMER, OPERATOR, ADMIN | Orders by customer |
| GET | `/api/orders/stats` | OPERATOR, ADMIN | Lifecycle counters + outbox backlog |

Create request/response:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: demo-001' \
  -d '{"customerId":"customer-1","sku":"SKU-001","quantity":2,"amount":49.99}'
```

```json
{
  "orderId": "7f3c2b8e-…",
  "customerId": "customer-1",
  "sku": "SKU-001",
  "quantity": 2,
  "amount": 49.99,
  "status": "CONFIRMING_INVENTORY",
  "cancellationReason": null,
  "createdAt": "2026-12-15T06:10:02Z",
  "updatedAt": "2026-12-15T06:10:02Z",
  "replayed": false
}
```

Replaying the same `Idempotency-Key` returns HTTP **200** with `"replayed": true` and the
original order — never a duplicate.

`status` lifecycle: `PENDING → CONFIRMING_INVENTORY → CONFIRMING_PAYMENT → CONFIRMED`,
with `CANCELLED` reachable from either intermediate state (inventory failure or payment
decline). `stats` returns
`{pending, confirmingInventory, confirmingPayment, confirmed, cancelled, pendingOutbox}`.

## Inventory Service (`/api/inventory`)

| Method | Path | Roles | Description |
|---|---|---|---|
| GET | `/api/inventory` | OPERATOR, ADMIN | All stock records |
| GET | `/api/inventory/{sku}` | CUSTOMER, OPERATOR, ADMIN | Stock by SKU (Redis-cached, 60 s TTL, evicted on mutation) |
| GET | `/api/inventory/low-stock` | OPERATOR, ADMIN | SKUs at/below reorder threshold |
| POST | `/api/inventory/adjust` | OPERATOR, ADMIN | Adjust stock (`{sku, productName?, delta}`) |
| POST | `/api/inventory/seed?sku=&productName=&quantity=&reorderThreshold=` | ADMIN | Seed stock |
| POST | `/api/inventory/{sku}/reserve?orderId=&quantity=` | OPERATOR, ADMIN | Manual reservation trigger (idempotent per order) |

Stock record shape:

```json
{
  "id": 1, "sku": "SKU-001", "productName": "Premium Widget Alpha",
  "available": 486, "reserved": 14, "netAvailable": 472,
  "reorderThreshold": 50, "belowReorderThreshold": false,
  "updatedAt": "2026-12-15T06:14:11Z"
}
```

Reservation semantics: `available` is physical stock; `reserved` is committed to in-flight
orders; `netAvailable = available − reserved` is the sellable quantity. Reservations use a
pessimistic write lock (`SELECT … FOR UPDATE`) — concurrent reservation attempts serialize on
the row and overselling is impossible. Duplicate reservation attempts for the same
`orderId` are no-ops.

Failure payload (`409`):

```json
{ "error": "Insufficient stock", "sku": "SKU-005", "requested": 40, "available": 12, "timestamp": "…" }
```

## Payment Service (`/api/payments`)

| Method | Path | Roles | Description |
|---|---|---|---|
| POST | `/api/payments/simulate` | CUSTOMER, OPERATOR, ADMIN | Simulated authorization (idempotent per orderId) |
| GET | `/api/payments/order/{orderId}` | CUSTOMER, OPERATOR, ADMIN | Payment outcome for an order |
| GET | `/api/payments/stats` | OPERATOR, ADMIN | Approved / declined totals |

Request:

```bash
curl -X POST http://localhost:8080/api/payments/simulate \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: pay-001' \
  -d '{"orderId":"7f3c2b8e-…","customerId":"customer-1","amount":49.99}'
```

Simulator heuristics (deterministic, for saga demonstration):
declines when `amount > 999.99` ("single-transaction limit") or whole-dollar amounts
(`.00`, "card declined"); every other amount is approved. Repeated simulate calls for the
same `orderId` return the recorded outcome with `"replayed": true`.

## Notification Service (`/api/notifications`)

| Method | Path | Roles | Description |
|---|---|---|---|
| GET | `/api/notifications?limit=50` | OPERATOR, ADMIN | Recent emitted notifications |
| GET | `/api/notifications/stats` | OPERATOR, ADMIN | `{service, status, totalSent}` |
| GET | `/api/notifications/health-summary` | public | Liveness summary |

## Gateway & actuator endpoints

| Method | Path | Description |
|---|---|---|
| GET | `/actuator/health/readiness`, `/actuator/health/liveness` | Kubernetes probes (all services) |
| GET | `/actuator/prometheus` | Metrics exposition (`nexusgrid_*` custom + JVM/HTTP) |
| GET | `/actuator/gateway/routes` (gateway) | Effective route table |
| ANY | `/fallback/{orders,inventory,payments,notifications}` | Circuit-breaker degraded responses (`503`) |

Degraded fallback body:

```json
{ "error": "Service temporarily unavailable", "service": "inventory-service",
  "message": "Circuit breaker is OPEN. Please retry after a few seconds.", "timestamp": "…" }
```

## Kafka topic contracts (`libraries/common-events`)

| Topic | Producer | Consumers |
|---|---|---|
| `nexusgrid.order.created` | order-service (outbox) | inventory-service |
| `nexusgrid.inventory.reserved` / `.reserve-failed` | inventory-service | order-service |
| `nexusgrid.payment.request` | order-service (outbox) | payment-service |
| `nexusgrid.payment.processed` | payment-service | order-service |
| `nexusgrid.order.confirmed` / `.cancelled` | order-service | notification-service, inventory-service (cancel → release) |
| `nexusgrid.dlq.*` | consumer error handlers | operations replay tooling |

All payload schemas are the `com.nexusgrid.events` records; consumers deserialize with
`jackson-datatype-jsr310` and every consumer is idempotent (unique-key guards + state-machine
transition guards). Retries use exponential backoff 1s→2s→4s→8s then dead-letter.
