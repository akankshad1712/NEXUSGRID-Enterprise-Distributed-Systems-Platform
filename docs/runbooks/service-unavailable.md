# Runbook: service unavailable

1. Check `/actuator/health` and Kubernetes pod status.
2. Inspect recent deployment, configuration and dependency changes.
3. Check CPU, memory, thread pools, connection pools and restart counts.
4. Inspect logs using trace/correlation IDs.
5. Check PostgreSQL, Kafka and Redis health independently.
6. If a recent release caused the incident, roll back using the deployment pipeline.
7. Verify readiness, error rate and latency after recovery.
8. Record timeline, root cause, customer impact and follow-up actions.

Do not manually delete Kafka offsets or database records during incident response without an approved recovery plan.
