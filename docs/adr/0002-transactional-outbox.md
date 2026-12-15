# ADR-0002: Use a transactional outbox for order event publishing

**Status:** Accepted

## Context

Order creation must persist durably and notify downstream services (inventory reservation)
via Kafka. Publishing to Kafka inside the database transaction risks lost events if the
broker call fails after commit; publishing after commit without persistence risks ghost
events if the process dies between commit and send.

## Decision

Persist an `outbox_events` row in the same PostgreSQL transaction as the order write, and
drain unpublished rows with a scheduled publisher (`OutboxPublisher`) that marks rows
published after a successful broker ack (`acks=all`, idempotent producer).

## Consequences

- Delivery becomes at-least-once ⇒ consumers must be idempotent (uniqueness guards on
  `order_id`), accepted explicitly in ADR-0004.
- Adds a background scheduler and a table to manage; publication latency is bounded by the
  500 ms polling interval.
- Poison-pill protection (attempts cap + DLQ topics) and a backlog gauge are required to keep
  the pipeline observable — both implemented and alerted on.
- Alternative considered: Kafka transactional `sendOffsetsInTransaction`/exactly-once
  streaming — rejected because business writes live in PostgreSQL, not Kafka state stores,
  so a dual-write bridge remains necessary regardless.
