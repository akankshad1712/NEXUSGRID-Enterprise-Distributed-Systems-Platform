# Fault-Injection Results — Toxiproxy / Chaos Suite

Reproduce with `testing/chaos/README.md` (compose profile `chaos`). Record observations here.

## Scenario 1 — Kafka outage → outbox durability

| Observation | Expected | Measured |
|---|---|---|
| Order create during outage | 201 (business path unaffected) | _record_ |
| Outbox pending during outage | rises while broker unreachable | _record_ |
| Outbox pending after toxic removed | drains to 0 within seconds | _record_ |
| Downstream events delivered after recovery | all events present (duplicates tolerated idempotently) | _record_ |

## Scenario 2 — Inventory outage → circuit breaker

| Observation | Expected | Measured |
|---|---|---|
| Gateway response after breaker opens | 503 fallback JSON `/fallback/inventory` | _record_ |
| Order create during outage | still 201 (event-driven decoupling) | _record_ |
| Recovery after restart | route heals without gateway restart | _record_ |

## Scenario 3 — Latency injection → time limiter

| Observation | Expected | Measured |
|---|---|---|
| Order route under +8 s downstream latency | TimeLimiter trips at 5 s, fallback served | _record_ |
| Request thread pool saturation | none (reactive gateway) | _record_ |
