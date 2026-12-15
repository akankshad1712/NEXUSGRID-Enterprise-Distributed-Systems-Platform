# ADR 0001: Service boundaries

Status: Accepted for the learning/reference implementation.

Decision: Separate gateway, order, inventory, payment and notification deployables. Order/inventory/payment own distinct PostgreSQL databases.

Consequences: Independent deployment and scaling are possible, but cross-service workflows require asynchronous coordination, observability and operational discipline.
