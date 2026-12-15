# ADR-0004: At-least-once delivery with idempotent consumers everywhere

**Status:** Accepted

## Context

Kafka preserves order within a partition and guarantees redelivery until ack, which yields
at-least-once semantics under rebalances, retries and outbox replays.

## Decision

Accept at-least-once and make every effect idempotent:
- order creation: unique `idempotency_key` with replay responses;
- inventory reservation: unique `inventory_reservations.order_id`;
- payment authorization: unique `payment_records.order_id`;
- saga transitions: state-machine guards rejecting illegal/duplicate transitions;
- notifications: content-stable emission with buffered de-duplication.

Retry policy: exponential backoff 1→2→4→8 s (4 attempts), then route to per-domain
dead-letter topics (`nexusgrid.dlq.*`) for operational replay.

## Consequences

- Duplicate suppression cost is one unique index lookup per event.
- DLQ topics require monitoring (alerts included) and a documented replay procedure
  (docs/runbooks/kafka-dlq.md).
- Exactly-once pipelines (Kafka EOS transactions) were rejected: they don't span the
  PostgreSQL side effects that dominate this platform.
