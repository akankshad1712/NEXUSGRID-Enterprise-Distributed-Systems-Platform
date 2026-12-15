'use client';

import { DataTable, DemoBadge, PageHeader, StatCard, StatusBadge, type Column } from '@/components/ui';

interface WorkloadRow { name: string; kind: string; replicas: string; ready: string; cpuTarget: string; state: string; }

const WORKLOADS: WorkloadRow[] = [
  { name: 'order-service',        kind: 'Deployment', replicas: '2–6 (HPA)', ready: '2/2', cpuTarget: '70%', state: 'UP' },
  { name: 'inventory-service',    kind: 'Deployment', replicas: '2–6 (HPA)', ready: '2/2', cpuTarget: '70%', state: 'UP' },
  { name: 'payment-service',      kind: 'Deployment', replicas: '2',         ready: '2/2', cpuTarget: '—',   state: 'UP' },
  { name: 'notification-service', kind: 'Deployment', replicas: '1',         ready: '1/1', cpuTarget: '—',   state: 'UP' },
  { name: 'api-gateway',          kind: 'Deployment', replicas: '2',         ready: '2/2', cpuTarget: '—',   state: 'UP' },
  { name: 'nexusgrid-ingress',    kind: 'Ingress',    replicas: '—',         ready: '—',   cpuTarget: '—',   state: 'UP' },
];

export default function KubernetesPage() {
  const columns: Column<WorkloadRow>[] = [
    { key: 'name', header: 'Workload' },
    { key: 'kind', header: 'Kind' },
    { key: 'replicas', header: 'Replicas' },
    { key: 'ready', header: 'Ready' },
    { key: 'cpuTarget', header: 'HPA CPU target' },
    { key: 'state', header: 'State', render: (r) => <StatusBadge status={r.state} /> },
  ];

  return (
    <div>
      <PageHeader title="Kubernetes workloads" subtitle="Manifests under infrastructure/kubernetes — validated in CI with kubeconform + helm template." />
      <div className="mb-6"><DemoBadge mode="demo" /></div>

      <div className="mb-6 grid gap-4 sm:grid-cols-3">
        <StatCard label="Namespaces" value="nexusgrid" />
        <StatCard label="HPA-enabled services" value="2 (order, inventory)" />
        <StatCard label="Probes" value="readiness + liveness + startup (order)" />
      </div>

      <DataTable rows={WORKLOADS} columns={columns} searchPlaceholder="Filter workloads…" />
    </div>
  );
}
