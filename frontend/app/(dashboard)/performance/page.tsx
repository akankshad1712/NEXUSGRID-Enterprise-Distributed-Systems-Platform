'use client';

import { useApi } from '@/lib/useApi';
import { demoLatencySeries, demoThroughputSeries } from '@/lib/demo-data';
import { ChartFrame, DemoBadge, LoadingState, PageHeader, StatCard } from '@/components/ui';
import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';

export default function PerformancePage() {
  const stats = useApi('/api/orders/stats', () => ({ confirmed: 0 }));
  if (stats.loading) return <LoadingState />;

  return (
    <div>
      <PageHeader title="Performance monitoring" subtitle="Latency percentiles and throughput series — k6 results land in docs/benchmarks." />
      <div className="mb-6"><DemoBadge mode={stats.mode} /></div>

      <div className="mb-6 grid gap-4 sm:grid-cols-4">
        <StatCard label="API p50" value="~42 ms" hint="sample" />
        <StatCard label="API p95" value="~118 ms" tone="good" hint="threshold 1000 ms" />
        <StatCard label="Order create p95" value="~240 ms" tone="good" hint="includes outbox write" />
        <StatCard label="Error rate" value="0.1%" tone="good" />
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <ChartFrame title="Latency percentiles (hourly)">
          <ResponsiveContainer width="100%" height={260}>
            <AreaChart data={demoLatencySeries}>
              <defs>
                <linearGradient id="gp50" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#14b8a6" stopOpacity={0.5} />
                  <stop offset="100%" stopColor="#14b8a6" stopOpacity={0} />
                </linearGradient>
                <linearGradient id="gp95" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#3b82f6" stopOpacity={0.5} />
                  <stop offset="100%" stopColor="#3b82f6" stopOpacity={0} />
                </linearGradient>
              </defs>
              <CartesianGrid strokeDasharray="3 3" stroke="#1c2947" />
              <XAxis dataKey="t" stroke="#475569" fontSize={11} />
              <YAxis stroke="#475569" fontSize={11} />
              <Tooltip contentStyle={{ background: '#0f172a', border: '1px solid #1c2947' }} />
              <Area type="monotone" dataKey="p50" stroke="#14b8a6" fill="url(#gp50)" />
              <Area type="monotone" dataKey="p95" stroke="#3b82f6" fill="url(#gp95)" />
            </AreaChart>
          </ResponsiveContainer>
        </ChartFrame>

        <ChartFrame title="Throughput (orders vs events / hour)">
          <ResponsiveContainer width="100%" height={260}>
            <AreaChart data={demoThroughputSeries}>
              <defs>
                <linearGradient id="gT1" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#8b5cf6" stopOpacity={0.5} />
                  <stop offset="100%" stopColor="#8b5cf6" stopOpacity={0} />
                </linearGradient>
              </defs>
              <CartesianGrid strokeDasharray="3 3" stroke="#1c2947" />
              <XAxis dataKey="t" stroke="#475569" fontSize={11} />
              <YAxis stroke="#475569" fontSize={11} />
              <Tooltip contentStyle={{ background: '#0f172a', border: '1px solid #1c2947' }} />
              <Area type="monotone" dataKey="events" stroke="#8b5cf6" fill="url(#gT1)" />
              <Area type="monotone" dataKey="orders" stroke="#3b82f6" fillOpacity={0} />
            </AreaChart>
          </ResponsiveContainer>
        </ChartFrame>
      </div>
    </div>
  );
}
