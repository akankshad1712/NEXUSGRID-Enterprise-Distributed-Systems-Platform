'use client';

import { useApi } from '@/lib/useApi';
import { demoEventStats } from '@/lib/demo-data';
import { DataTable, DemoBadge, LoadingState, PageHeader, StatusBadge, type Column } from '@/components/ui';

interface ConsumerRow {
  group: string; topic: string; members: number; lag: number; state: string;
}

const GROUPS = [
  { group: 'order-service-saga',       topics: ['nexusgrid.inventory.reserved', 'nexusgrid.inventory.reserve-failed', 'nexusgrid.payment.processed'] },
  { group: 'inventory-service-saga',   topics: ['nexusgrid.order.created', 'nexusgrid.order.cancelled'] },
  { group: 'payment-service-saga',     topics: ['nexusgrid.payment.request'] },
  { group: 'notification-service',     topics: ['nexusgrid.order.confirmed', 'nexusgrid.order.cancelled'] },
];

function buildRows(): ConsumerRow[] {
  return GROUPS.flatMap((g) =>
    g.topics.map((t) => {
      const stat = demoEventStats.find((s) => s.topic === t);
      return { group: g.group, topic: t, members: 3, lag: stat?.consumerLag ?? 0, state: 'STABLE' };
    }),
  );
}

export default function ConsumersPage() {
  const stats = useApi('/api/notifications/stats', () => ({ totalSent: 0 }));
  if (stats.loading) return <LoadingState />;

  const rows = buildRows();
  const columns: Column<ConsumerRow>[] = [
    { key: 'group', header: 'Consumer group' },
    { key: 'topic', header: 'Subscribed topic' },
    { key: 'members', header: 'Members' },
    { key: 'lag', header: 'Lag' },
    { key: 'state', header: 'State', render: (r) => <StatusBadge status={r.state === 'STABLE' ? 'UP' : 'DEGRADED'} /> },
  ];

  return (
    <div>
      <PageHeader title="Kafka consumer monitoring" subtitle="Group assignments, membership and lag per subscription (3-partition topics)." />
      <div className="mb-6"><DemoBadge mode="demo" /></div>
      <DataTable rows={rows} columns={columns} searchPlaceholder="Filter groups or topics…" emptyLabel="No consumer groups registered." />
    </div>
  );
}
