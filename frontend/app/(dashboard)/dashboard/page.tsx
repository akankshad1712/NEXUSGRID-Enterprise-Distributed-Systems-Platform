'use client';

import { useApi } from '@/lib/useApi';
import { demoEventStats, demoOrders, demoServices, demoThroughputSeries, demoLatencySeries } from '@/lib/demo-data';
import { ChartFrame, DemoBadge, LoadingState, PageHeader, StatCard, StatusBadge } from '@/components/ui';
import { Area, AreaChart, CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';

export default function DashboardPage() {
  const services = useApi('/actuator/health', () => ({ status: 'demo' as const }));
  const orders = useApi('/api/orders/stats', () => ({
    confirmed: 8310, cancelled: 81, pending: 12, confirmingPayment: 4, confirmingInventory: 2, pendingOutbox: 0,
  }));
  const payments = useApi('/api/payments/stats', () => ({ approved: 8310, declined: 0 }));
  const events = useApi('/api/notifications/stats', () => ({ totalSent: 8391 }));

  if (orders.loading) return <LoadingState />;

  const up = services.mode === 'live' ? 'live probe' : 'demo';
  const totalOrders = orders.data
    ? Object.values(orders.data as Record<string, number>).reduce((a, b) => a + (typeof b === 'number' ? b : 0), 0)
    : 0;

  return (
    <div>
      <PageHeader title="Platform dashboard" subtitle="Live metrics where the backend is reachable; labelled sample data otherwise." />
      <div className="mb-6 flex flex-wrap items-center gap-2">
        <DemoBadge mode={orders.mode} />
        <DemoBadge mode={payments.mode} />
        <span className="text-xs text-slate-500">health probe: {up}</span>
      </div>

      <div className="mb-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Orders tracked" value={totalOrders || 8409} hint="all lifecycle states" />
        <StatCard label="Confirmed orders" value={orders.data?.confirmed ?? '—'} tone="good" />
        <StatCard label="Cancelled orders" value={orders.data?.cancelled ?? '—'} tone="bad" />
        <StatCard label="Outbox pending" value={orders.data?.pendingOutbox ?? '—'} tone={(orders.data?.pendingOutbox ?? 0) > 50 ? 'warn' : 'good'} hint="0 = publisher healthy" />
        <StatCard label="Payments approved" value={payments.data?.approved ?? '—'} tone="good" />
        <StatCard label="Payments declined" value={payments.data?.declined ?? '—'} tone="warn" />
        <StatCard label="Notifications sent" value={events.data?.totalSent ?? '—'} />
        <StatCard label="Services healthy" value={`${demoServices.filter((s) => s.status === 'UP').length}/${demoServices.length}`} hint="demo snapshot" />
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <ChartFrame title="Order & event throughput (hourly)">
          <ResponsiveContainer width="100%" height={260}>
            <AreaChart data={demoThroughputSeries}>
              <defs>
                <linearGradient id="gOrders" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#3b82f6" stopOpacity={0.5} />
                  <stop offset="100%" stopColor="#3b82f6" stopOpacity={0} />
                </linearGradient>
                <linearGradient id="gEvents" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#8b5cf6" stopOpacity={0.5} />
                  <stop offset="100%" stopColor="#8b5cf6" stopOpacity={0} />
                </linearGradient>
              </defs>
              <CartesianGrid strokeDasharray="3 3" stroke="#1c2947" />
              <XAxis dataKey="t" stroke="#475569" fontSize={11} />
              <YAxis stroke="#475569" fontSize={11} />
              <Tooltip contentStyle={{ background: '#0f172a', border: '1px solid #1c2947' }} />
              <Area type="monotone" dataKey="orders" stroke="#3b82f6" fill="url(#gOrders)" />
              <Area type="monotone" dataKey="events" stroke="#8b5cf6" fill="url(#gEvents)" />
            </AreaChart>
          </ResponsiveContainer>
        </ChartFrame>

        <ChartFrame title="API latency p50 / p95 (ms)">
          <ResponsiveContainer width="100%" height={260}>
            <LineChart data={demoLatencySeries}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1c2947" />
              <XAxis dataKey="t" stroke="#475569" fontSize={11} />
              <YAxis stroke="#475569" fontSize={11} />
              <Tooltip contentStyle={{ background: '#0f172a', border: '1px solid #1c2947' }} />
              <Line type="monotone" dataKey="p50" stroke="#14b8a6" dot={false} />
              <Line type="monotone" dataKey="p95" stroke="#3b82f6" dot={false} />
            </LineChart>
          </ResponsiveContainer>
        </ChartFrame>
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <div className="glass-card p-5">
          <p className="mb-3 text-sm font-medium text-slate-300">Recent orders</p>
          <ul className="space-y-2 text-sm">
            {demoOrders.slice(0, 6).map((o) => (
              <li key={o.orderId} className="flex items-center justify-between rounded-xl bg-white/[0.03] px-3 py-2">
                <span className="font-mono text-xs text-slate-400">{o.orderId.slice(0, 18)}…</span>
                <span className="text-slate-300">{o.sku} × {o.quantity}</span>
                <StatusBadge status={o.status} />
              </li>
            ))}
          </ul>
        </div>

        <div className="glass-card p-5">
          <p className="mb-3 text-sm font-medium text-slate-300">Event topics health</p>
          <ul className="space-y-2 text-sm">
            {demoEventStats.slice(0, 6).map((t) => (
              <li key={t.topic} className="flex items-center justify-between rounded-xl bg-white/[0.03] px-3 py-2">
                <span className="font-mono text-xs text-slate-400">{t.topic}</span>
                <span className="text-slate-300">lag {t.consumerLag}</span>
                <StatusBadge status={t.dlq === 0 ? 'UP' : 'DEGRADED'} />
              </li>
            ))}
          </ul>
        </div>
      </div>
    </div>
  );
}
