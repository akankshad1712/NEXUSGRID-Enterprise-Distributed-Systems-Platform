# Replication / Failover Drill Results

Fill in after executing `docs/runbooks/postgresql-replication.md`.

| Stage | Timestamp | Duration | Evidence |
|---|---|---|---|
| Streaming replication established | _record_ | — | `pg_stat_replication.state = streaming` |
| Primary write visible on replica | _record_ | _record_ | row count query |
| Primary stopped | _record_ | — | docker ps |
| Replica promoted | _record_ | _record_ | `pg_ctl promote` log |
| First successful order write on new primary | _record_ | _record_ | POST /api/orders 201 |
| Outbox drained post-recovery | _record_ | _record_ | outbox gauge 0 |
