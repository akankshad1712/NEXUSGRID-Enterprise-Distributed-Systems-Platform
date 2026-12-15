# k6 Load-Test Results — ORDER CREATION

> Method (reproduce from a clean checkout):
> ```bash
> docker compose -f infrastructure/docker/docker-compose.yml up --build -d
> k6 run testing/performance/orders.js             # BASE_URL defaults to :8080
> k6 run testing/performance/idempotency-replay.js  # duplicate-submission storm
> ```
> Thresholds enforced by the scripts: http_req_failed rate < 5%, p95 < 1000 ms,
> replay storm error rate < 1%.

Paste your measured summary blocks below — do not pre-fill numbers you have not measured.

## Throughput / latency — orders.js

| Metric | Value |
|---|---|
| http_reqs | _record_ |
| http_req_duration p50 / p95 / p99 (ms) | _record_ |
| http_req_failed rate | _record_ |
| Checks passed | _record_ |
| Notes (host, JVM heap, DB size) | _record_ |

## Idempotency storm — idempotency-replay.js

| Metric | Value |
|---|---|
| VUs × iterations | _record_ |
| Status 201 count (must be exactly 1) | _record_ |
| Status 200 count (replays) | _record_ |
| 5xx count (must be 0) | _record_ |

Post-condition check: `/api/orders/stats` confirmed count increases by exactly one for the
shared idempotency key.
