'use client';

import { DataTable, DemoBadge, PageHeader, StatusBadge, type Column } from '@/components/ui';

interface InfraRow { component: string; kind: string; image: string; persistence: string; state: string; }

const INFRA: InfraRow[] = [
  { component: 'order-db',       kind: 'PostgreSQL 16', image: 'postgres:16-alpine',    persistence: 'order-db-data volume',     state: 'UP' },
  { component: 'inventory-db',  kind: 'PostgreSQL 16', image: 'postgres:16-alpine',    persistence: 'inventory-db-data volume', state: 'UP' },
  { component: 'payment-db',    kind: 'PostgreSQL 16', image: 'postgres:16-alpine',    persistence: 'payment-db-data volume',   state: 'UP' },
  { component: 'kafka',         kind: 'KRaft broker',  image: 'apache/kafka:3.9.0',    persistence: 'kafka-data volume',        state: 'UP' },
  { component: 'redis',         kind: 'Cache',         image: 'redis:7-alpine',        persistence: 'redis-data volume',        state: 'UP' },
  { component: 'keycloak',      kind: 'OIDC IdP',      image: 'quay.io/keycloak:26.0', persistence: 'keycloak-data volume',      state: 'UP' },
  { component: 'prometheus',    kind: 'Metrics',       image: 'prom/prometheus:v2.55', persistence: 'prometheus-data volume',    state: 'UP' },
  { component: 'grafana',       kind: 'Dashboards',    image: 'grafana/grafana:11.4', persistence: 'grafana-data volume',       state: 'UP' },
  { component: 'jaeger',        kind: 'Tracing',       image: 'jaegertracing:1.62',   persistence: 'in-memory (dev)',          state: 'UP' },
];

export default function InfrastructurePage() {
  const columns: Column<InfraRow>[] = [
    { key: 'component', header: 'Component' },
    { key: 'kind', header: 'Role' },
    { key: 'image', header: 'Image' },
    { key: 'persistence', header: 'Persistence' },
    { key: 'state', header: 'State', render: (r) => <StatusBadge status={r.state} /> },
  ];

  return (
    <div>
      <PageHeader title="Infrastructure overview" subtitle="Compose stack components backing the platform (docker compose ps reflects real state)." />
      <div className="mb-6"><DemoBadge mode="demo" /></div>
      <DataTable rows={INFRA} columns={columns} searchPlaceholder="Filter components…" />
    </div>
  );
}
