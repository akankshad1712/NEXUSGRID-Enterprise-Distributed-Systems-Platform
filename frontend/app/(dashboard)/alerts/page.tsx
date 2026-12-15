'use client';

import { DataTable, DemoBadge, PageHeader, StatCard, StatusBadge, type Column } from '@/components/ui';

interface AlertRow { alert: string; severity: string; condition: string; status: string; }

const ALERTS: AlertRow[] = [
  { alert: 'ServiceDown',                severity: 'critical', condition: 'up == 0 for 1m',                     status: 'UP' },
  { alert: 'HighErrorRate',              severity: 'warning',  condition: '5xx ratio > 5% for 2m',              status: 'UP' },
  { alert: 'SlowResponses',              severity: 'warning',  condition: 'P95 latency > 1 s for 3m',           status: 'UP' },
  { alert: 'OutboxBacklogHigh',           severity: 'warning',  condition: 'pending outbox > 100 for 2m',         status: 'UP' },
  { alert: 'OutboxPublisherStuck',       severity: 'critical', condition: 'pending outbox > 500 for 5m',         status: 'UP' },
  { alert: 'LowInventoryReservationSuccess', severity: 'warning', condition: 'reservation failure rate > 30%',   status: 'UP' },
  { alert: 'HighPaymentDeclineRate',      severity: 'warning',  condition: 'declines > 50% of outcomes',         status: 'UP' },
  { alert: 'JvmMemoryHigh',              severity: 'warning',  condition: 'heap > 85% for 5m',                   status: 'UP' },
];

const INCIDENTS = [
  { title: 'None open', detail: 'Runbooks: docs/runbooks/service-unavailable.md, docs/runbooks/outbox-stuck.md' },
];

export default function AlertsPage() {
  const columns: Column<AlertRow>[] = [
    { key: 'alert', header: 'Alert rule' },
    { key: 'severity', header: 'Severity', render: (r) => <StatusBadge status={r.severity === 'critical' ? 'DOWN' : 'DEGRADED'} /> },
    { key: 'condition', header: 'Firing condition' },
    { key: 'status', header: 'Panel state', render: (r) => <StatusBadge status={r.status} /> },
  ];

  return (
    <div>
      <PageHeader title="Alerts & incident management" subtitle="Prometheus alert_rules.yml evaluates in-cluster; this panel mirrors the rule inventory." />
      <div className="mb-6"><DemoBadge mode="demo" /></div>

      <div className="mb-6 grid gap-4 sm:grid-cols-3">
        <StatCard label="Open incidents" value="0" tone="good" />
        <StatCard label="Active alert rules" value={ALERTS.length} />
        <StatCard label="Runbooks" value={INCIDENTS[0].detail.split(', ').length} />
      </div>

      <DataTable rows={ALERTS} columns={columns} searchPlaceholder="Filter alert rules…" />

      <div className="glass-card mt-6 p-5 text-sm text-slate-400">
        <p className="font-medium text-slate-300">Incident queue</p>
        <p className="mt-2">{INCIDENTS[0].title} — {INCIDENTS[0].detail}</p>
      </div>
    </div>
  );
}
