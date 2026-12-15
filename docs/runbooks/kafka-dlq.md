# Runbook — Dead-letter queue triage & replay

**Symptoms.** Events appear on `nexusgrid.dlq.{order,inventory,payment,notification}`;
consumer lag stops growing for the original topic; business objects stuck in an
intermediate state.

## Inspect

```bash
docker compose -f infrastructure/docker/docker-compose.yml exec kafka \
  /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server localhost:9092 --topic nexusgrid.dlq.inventory --from-beginning
```

Downstream service logs carry the serialization/validation error with the traceId of the
failing record (JSON logs include `traceId`/`spanId`).

## Triage

1. Parse the payload: malformed JSON ⇒ producer bug; valid JSON but unknown record shape ⇒
   contract mismatch between the publishing service and `libraries/common-events`.
2. Fix code/contract; deploy.
3. Replay by re-publishing the payload to the ORIGINAL topic with the same key:
   ```bash
   docker compose -f infrastructure/docker/docker-compose.yml exec kafka \
     /opt/kafka/bin/kafka-console-producer.sh \
       --bootstrap-server localhost:9092 --topic nexusgrid.inventory.reserve \
       --property parse.key=true --property key.separator='|'
   # paste: <orderId>|<original JSON payload>
   ```
   Idempotent consumer guards make a safe replay; duplicates are no-ops.

## Verify

- DLQ topic receives no new records.
- The affected order completes or cancels with the expected terminal status.
