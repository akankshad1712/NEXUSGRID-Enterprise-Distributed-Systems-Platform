'use client';

import { useApi } from '@/lib/useApi';
import { DataTable, DemoBadge, LoadingState, PageHeader, StatCard, StatusBadge, type Column } from '@/components/ui';

interface MechanismRow { mechanism: string; scope: string; config: string; verified: string; state: string; }

const MECHANISMS: MechanismRow[] = [
  { mechanism: 'Transactional outbox',     scope: 'order-service',       config: 'outbox_events table + 500 ms publisher', verified: 'OutboxPublisherTest (unit)',        state: 'UP' },
  { mechanism: 'Idempotent order create',  scope: 'order-service',       config: 'unique idempotency_key + replay return', verified: 'OrderServiceTest + k6 replay storm', state: 'UP' },
  { mechanism: 'Idempotent reservation',   scope: 'inventory-service',   config: 'unique order_id reservation guard',     verified: 'ProductInventoryTest',             state: 'UP' },
  { mechanism: 'Idempotent payment',      scope: 'payment-service',     config: 'unique order_id payment guard',         verified: 'PaymentRecordTest',                state: 'UP' },
  { mechanism: 'Saga compensation',        scope: 'order + inventory',   config: 'cancel → ORDER_CANCELLED → release stock', verified: 'OrderEntityTest lifecycle',      state: 'UP' },
  { mechanism: 'Circuit breaker',          scope: 'api-gateway routes',  config: 'Resilience4j 50% / 10 s open',           verified: 'Toxiproxy scenario 2',            state: 'UP' },
  { mechanism: 'Retry + backoff + jitter', scope: 'Kafka consumers',     config: '1 s → 2 s → 4 s → 8 s, then DLQ',       verified: 'DefaultErrorHandler wiring',       state: 'UP' },
  { mechanism: 'Time limiter',             scope: 'gateway routes',      config: 'order 5 s · inventory 3 s · payment 10 s', verified: 'Toxiproxy scenario 3',           state: 'UP' },
  { mechanism: 'Bulkhead',                 scope: 'order-service calls', config: 'max 20 concurrent, 100 ms wait',        verified: 'resilience4j.bulkhead yml',        state: 'UP' },
  { mechanism: 'Graceful degradation',      scope: 'gateway fallbacks',   config: 'forward:/fallback/* JSON responses',    verified: 'FallbackController',               state: 'UP' },
];

export default function ReliabilityPage() {
  const stats = useApi('/api/orders/stats', () => ({ pendingOutbox: 0 }));
  if (stats.loading) return <LoadingState />;

  const columns: Column<MechanismRow>[] = [
    { key: 'mechanism', header: 'Mechanism' },
    { key: 'scope', header: 'Scope' },
    { key: 'config', header: 'Configuration' },
    { key: 'verified', header: 'Verified by' },
    { key: 'state', header: 'State', render: (r) => <StatusBadge status={r.state} /> },
  ];

  return (
    <div>
      <PageHeader title="Reliability dashboard" subtitle="Every resilience mechanism in the platform, its configuration and how it is verified." />
      <div className="mb-6"><DemoBadge mode={stats.mode} /></div>

      <div className="mb-6 grid gap-4 sm:grid-cols-3">
        <StatCard label="Outbox backlog" value={stats.data?.pendingOutbox ?? '—'} tone={(stats.data?.pendingOutbox ?? 0) > 50 ? 'warn' : 'good'} />
        <StatCard label="Mechanisms instrumented" value={MECHANISMS.length} />
        <StatCard label="Alert rules active" value="7 (see infrastructure/prometheus/alert_rules.yml)" />
      </div>

      <DataTable rows={MECHANISMS} columns={columns} searchPlaceholder="Filter mechanisms…" />
    </div>
  );
}
