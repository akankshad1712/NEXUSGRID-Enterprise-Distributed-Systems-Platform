# Runbook — PostgreSQL streaming replication demonstration & failover drill

> Status disclosure: local Compose intentionally runs single-node instances. The procedure
> below is the executable demonstration for replication and recovery. It has NOT been
> executed in this repository's CI; run it yourself on a disposable host and attach results
> to `docs/benchmarks/replication-results.md` before quoting outcomes.

## 1. Stand up a primary + replica pair (disposable demo)

```bash
docker network create pgdemo
# Primary
docker run -d --name pg-primary --network pgdemo -e POSTGRES_USER=nexus \
  -e POSTGRES_PASSWORD=change-me -e POSTGRES_DB=orders_db -p 55432:5432 postgres:16-alpine
# Replica base backup
docker run --rm --network pgdemo -e PGPASSWORD=change-me postgres:16-alpine \
  pg_basebackup -h pg-primary -U nexus -D /data -R -X stream -P
docker cp <container-id>:/data ./replica-data   # or bake an image from the backup
docker run -d --name pg-replica --network pgdemo -v ./replica-data:/var/lib/postgresql/data \
  -p 55433:5432 postgres:16-alpine
```

## 2. Prove replication

```bash
docker exec pg-primary psql -U nexus -d orders_db -c \
  "SELECT pg_create_physical_replication_slot('demo_slot');"
# write on primary
docker exec pg-primary psql -U nexus -d orders_db -c "INSERT INTO service_metadata DEFAULT VALUES;"
# read on replica
docker exec pg-replica psql -U nexus -d orders_db -c "SELECT count(*) FROM service_metadata;"
# observe streaming state
docker exec pg-primary psql -U nexus -d orders_db -c \
  "SELECT client_addr, state, sent_lsn, replay_lsn FROM pg_stat_replication;"
```

Expected: replica count includes the primary insert; `pg_stat_replication.state = streaming`.

## 3. Controlled failover drill

1. Stop writes: `docker stop pg-primary`.
2. Promote the replica:
   ```bash
   docker exec pg-replica pg_ctl promote -D /var/lib/postgresql/data
   ```
3. Repoint the service (single env change — no code):
   ```bash
   DB_HOST=pg-replica DB_PORT=5432 SPRING_PROFILES_ACTIVE=docker \
     mvn -pl apps/order-service spring-boot:run
   # or with compose: override the order-db service address and restart order-service
   ```
4. Hikari reconnects, Flyway validates schema history, and writes resume against the new
   primary. Orders unaffected mid-saga drain through the outbox (at-least-once) once Kafka
   and DB are both reachable — see outbox runbook.

## 4. Recovery / rebuild

- Provision a replacement replica from a fresh `pg_basebackup` of the new primary,
  recreate the slot, reattach, verify `streaming`, then restore the original host/port in
  service configuration.
- Record timings (detection → promotion → first successful write) in
  `docs/benchmarks/replication-results.md`.
