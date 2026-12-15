# Benchmark reporting

Record environment, commit SHA, dataset, test duration, virtual users, throughput,
p50/p95/p99 latency, error rate, CPU, memory and database connection usage.

Never publish invented performance numbers. After the gateway and services are running:

```bash
k6 run testing/performance/orders.js              # throughput/latency thresholds
k6 run testing/performance/idempotency-replay.js  # duplicate-submission storm
```

Fill the result templates:

- `load-results.md` — k6 throughput/latency + idempotency storm outcome tables.
- `fault-injection-results.md` — Toxiproxy scenarios (outbox durability, circuit-breaker
  fallback, time limiter) with expected-vs-measured columns.
- `replication-results.md` — PostgreSQL streaming-replication failover drill timings
  (procedure: docs/runbooks/postgresql-replication.md).

Attach the raw k6/stdout output alongside your interpretation.
