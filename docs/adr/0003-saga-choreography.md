# ADR-0003: Order saga as choreography with guarded state machine

**Status:** Accepted

## Context

Fulfilling an order spans inventory (own DB) and payment (own DB) with distinct failure
modes; no cross-service ACID transaction exists. A central orchestrator (e.g., a dedicated
saga engine) was considered.

## Decision

Implement the saga as event choreography with a strict state machine inside order-service
(`PENDING → CONFIRMING_INVENTORY → CONFIRMING_PAYMENT → CONFIRMED | CANCELLED`).
Each transition is guarded by the current status; compensation is event-driven:
`ORDER_CANCELLED` releases the inventory reservation. Payment is a simulator whose
decline heuristics exist specifically to exercise compensation.

## Consequences

- No extra orchestrator service to operate; failure logic lives beside the state it guards.
- Transition guards double as the idempotency mechanism for duplicated saga events.
- Cross-service debugging relies on trace/correlation IDs (provided) rather than a central
  saga log; a saga execution table can be added later if audit requirements grow.
- Timeout-based recovery (stuck CONFIRMING_* states) is a documented backlog item — see
  docs/IMPLEMENTATION-STATUS.md for the exact gap.
