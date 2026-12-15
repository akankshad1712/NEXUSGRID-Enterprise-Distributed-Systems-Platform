# ADR-0005: Pessimistic row lock for inventory reservations

**Status:** Accepted

## Context

Multiple concurrent orders may target the same SKU; overselling must be impossible, and
hot SKUs make lock contention a realistic concern.

## Decision

Reserve stock with `SELECT … FOR UPDATE` (`@Lock(PESSIMISTIC_WRITE)` on a dedicated
repository finder), then apply the `available/reserved` domain invariant and persist a
uniqueness-guarded reservation record. Ordinary (non-reservation) updates keep an optimistic
`@Version` column.

## Consequences

- Correctness is straightforward: serialized row updates cannot interleave the
  check-then-act on net-available stock.
- Contention on a single hot SKU serializes reservations — acceptable at current scale and
  measurable via reservation-success metrics; sharded stock rows are the documented escape
  hatch if p95 reservation latency degrades.
- The optimistic path remains available for low-contention updates, minimizing lock hold
  time overall.
