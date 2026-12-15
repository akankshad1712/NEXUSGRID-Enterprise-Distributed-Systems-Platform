# Fault-Injection / Chaos Testing — NEXUSGRID

This suite demonstrates graceful degradation under controlled network failure.

## Prerequisites

```bash
docker compose -f infrastructure/docker/docker-compose.yml up -d --profile chaos
```

Toxiproxy listens on `localhost:8474`. Applications talk to Kafka through the
proxy in this profile; adjust `KAFKA_BROKER` to `toxiproxy:9092` with a proxy
named `kafka` forwarding to `kafka:9092` before running the scenario.

## Scenario 1 — Kafka outage (outbox durability)

1. Create an order via the gateway.
2. Break the Kafka link:

   ```bash
   curl -X POST http://localhost:8474/proxies/kafka/toxics \
     -H 'Content-Type: application/json' \
     -d '{"type":"timeout","timeout_ms":0,"stream":"downstream"}'
   ```

3. Confirm order creation still returns 201 (business path unaffected).
4. Check the outbox gauge grows: `curl http://localhost:8081/actuator/prometheus | grep outbox`.
5. Remove the toxic:

   ```bash
   curl -X DELETE 'http://localhost:8474/proxies/kafka/toxics/timeout'
   ```

6. **Expected:** the outbox drains to zero within seconds and downstream
   consumers receive every event (at-least-once; idempotent consumers absorb
   duplicates).

## Scenario 2 — Downstream service outage (circuit breaker)

1. Stop inventory-service: `docker stop <inventory-container>`.
2. Continue creating orders.
3. **Expected:** gateway returns 503 with the fallback body from
   `/fallback/inventory` after the circuit opens; order creation itself still
   succeeds (event-driven decoupling).
4. Restart the service and confirm recovery without gateway restart.

## Scenario 3 — Latency injection (timeouts)

```bash
curl -X POST http://localhost:8474/proxies/order-service/toxics \
  -H 'Content-Type: application/json' \
  -d '{"type":"latency","latency_ms":8000,"stream":"downstream"}'
```

**Expected:** Resilience4j TimeLimiter trips at the configured
`timeoutDuration` (5s order route) and the fallback response is served rather
than hanging requests.

## Recording results

Copy measured observations into `docs/benchmarks/fault-injection-results.md`.
