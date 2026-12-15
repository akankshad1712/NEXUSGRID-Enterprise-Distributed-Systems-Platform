# Runbook — Outbox backlog / publisher stuck

**Symptoms.** `nexusgrid_outbox_pending` rising; alerts `OutboxBacklogHigh` (warn) or
`OutboxPublisherStuck` (critical) firing; orders stuck in `CONFIRMING_INVENTORY`.

## Diagnose

```bash
# Backlog gauge straight from the service
curl -s http://localhost:8081/actuator/prometheus | grep outbox

# Inspect unpublished rows + attempt counts / last errors
docker compose -f infrastructure/docker/docker-compose.yml exec order-db \
  psql -U nexus -d orders_db -c \
  "SELECT topic, attempts, left(last_error, 80) AS err, created_at
     FROM outbox_events WHERE published = false ORDER BY created_at LIMIT 20;"
```

## Common causes and fixes

1. **Kafka unreachable** (`last_error` mentions timeout/broker):
   ```bash
   docker compose -f infrastructure/docker/docker-compose.yml ps kafka
   docker logs <kafka-container> --tail 100
   # restore broker; the publisher drains automatically within seconds
   ```
2. **Poison payload** (`attempts >= 10`, serialization errors): quarantine is automatic;
   export the row, fix the contract/code, then replay:
   ```sql
   UPDATE outbox_events SET attempts = 0, last_error = NULL WHERE id = '<uuid>';
   ```
3. **Scheduler stopped** (no `OutboxPublisher processing` DEBUG lines): restart the
   order-service pod — rows are durable and will drain; no events are lost by design.

## Verify recovery

- Gauge returns to 0.
- Alert resolves after its `for:` window.
- A test order completes its saga end to end (`/api/orders/stats` lifecycle counters move).
