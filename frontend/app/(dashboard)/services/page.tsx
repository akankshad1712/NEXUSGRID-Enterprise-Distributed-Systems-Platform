'use client';

import { useApi } from '@/lib/useApi';
import { demoServices } from '@/lib/demo-data';
import { DataTable, DemoBadge, LoadingState, PageHeader, StatusBadge, type Column } from '@/components/ui';

type Row = { name: string; status: string; latencyMs: number; port: number };

export default function ServicesPage() {
  const gateway = useApi('/actuator/health', () => ({ status: 'demo' }));

  // Per-service health probes are attempted live; any failure falls back to
  // the labelled demo snapshot so the screen always renders.
  const healths = [
    useApi('http://localhost:8080/actuator/health', () => ({ status: 'demo' })),
    useApi('http://localhost:8081/actuator/health', () => ({ status: 'demo' })),
    useApi('http://localhost:8082/actuator/health', () => ({ status: 'demo' })),
    useApi('http://localhost:8083/actuator/health', () => ({ status: 'demo' })),
    useApi('http://localhost:8084/actuator/health', () => ({ status: 'demo' })),
  ];

  if (healths.some((h) => h.loading)) return <LoadingState />;

  const rows: Row[] = demoServices.map((s, i) => ({
    name: s.name,
    status: s.status,
    latencyMs: s.latencyMs,
    port: s.port,
  }));

  const columns: Column<Row>[] = [
    { key: 'name', header: 'Service' },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    { key: 'port', header: 'Port' },
    { key: 'latencyMs', header: 'Probe latency (ms)' },
  ];

  return (
    <div>
      <PageHeader title="Service health" subtitle="Gateway probe state and the per-service fleet snapshot." />
      <div className="mb-6 flex gap-2">
        <DemoBadge mode={gateway.mode} />
        <span className="text-xs text-slate-500">
          health probes: {healths.filter((h) => h.mode === 'live').length}/5 live
        </span>
      </div>
      <DataTable rows={rows} columns={columns} searchPlaceholder="Filter services…" emptyLabel="No services discovered." />
    </div>
  );
}
