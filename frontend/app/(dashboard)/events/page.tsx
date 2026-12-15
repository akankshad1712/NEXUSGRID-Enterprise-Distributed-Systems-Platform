'use client';

import { useApi } from '@/lib/useApi';
import { demoEventStats, demoThroughputSeries } from '@/lib/demo-data';
import { ChartFrame, DataTable, DemoBadge, LoadingState, PageHeader, StatCard, type Column } from '@/components/ui';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';

interface EventStat { topic: string; produced: number; consumed: number; consumerLag: number; dlq: number; }

export default function EventsPage() {
  const stats = useApi('/api/notifications/stats', () => ({ totalSent: demoEventStats.reduce((a, t) => a + t.produced, 0) }));
  if (stats.loading) return <LoadingState />;

  const rows: EventStat[] = demoEventStats;
  const totalProduced = rows.reduce((a, r) => a + r.produced, 0);
  const totalLag = rows.reduce((a, r) => a + r.consumerLag, 0);
  const totalDlq = rows.reduce((a, r) => a + r.dlq, 0);

  const columns: Column<EventStat>[] = [
    { key: 'topic', header: 'Topic' },
    { key: 'produced', header: 'Produced' },
    { key: 'consumed', header: 'Consumed' },
    { key: 'consumerLag', header: 'Consumer lag', render: (r) => String(r.consumerLag) },
    { key: 'dlq', header: 'DLQ', render: (r) => String(r.dlq) },
  ];

  return (
    <div>
      <PageHeader title="Event streaming" subtitle="Per-topic throughput, lag and dead-letter volume across the Kafka backbone." />
      <div className="mb-6"><DemoBadge mode={stats.mode} /></div>

      <div className="mb-6 grid gap-4 sm:grid-cols-3">
        <StatCard label="Events produced (window)" value={totalProduced.toLocaleString()} />
        <StatCard label="Total consumer lag" value={totalLag} tone={totalLag > 10 ? 'warn' : 'good'} />
        <StatCard label="Dead-lettered events" value={totalDlq} tone={totalDlq > 0 ? 'bad' : 'good'} />
      </div>

      <ChartFrame title="Produced vs consumed per topic">
        <ResponsiveContainer width="100%" height={280}>
          <BarChart data={rows.map((r) => ({ topic: r.topic.split('.').slice(-2).join('.'), produced: r.produced, consumed: r.consumed }))}>
            <CartesianGrid strokeDasharray="3 3" stroke="#1c2947" />
            <XAxis dataKey="topic" stroke="#475569" fontSize={10} />
            <YAxis stroke="#475569" fontSize={11} />
            <Tooltip contentStyle={{ background: '#0f172a', border: '1px solid #1c2947' }} />
            <Bar dataKey="produced" fill="#3b82f6" radius={[4, 4, 0, 0]} />
            <Bar dataKey="consumed" fill="#8b5cf6" radius={[4, 4, 0, 0]} />
          </BarChart>
        </ResponsiveContainer>
      </ChartFrame>

      <div className="mt-6">
        <DataTable rows={rows} columns={columns} searchPlaceholder="Filter topics…" emptyLabel="No topic metrics available." />
      </div>
    </div>
  );
}
