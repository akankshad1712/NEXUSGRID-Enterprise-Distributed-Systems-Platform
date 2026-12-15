'use client';

import { useState } from 'react';
import { useApi } from '@/lib/useApi';
import { DataTable, DemoBadge, LoadingState, PageHeader, StatCard, StatusBadge, type Column } from '@/components/ui';
import { apiFetch } from '@/lib/api';
import { useToast } from '@/components/Toast';

const demoPayments = Array.from({ length: 10 }).map((_, i) => ({
  orderId: `order-${1000 + i}`,
  customerId: `customer-${(i % 3) + 1}`,
  amount: 9.99 + i * 11.11,
  status: i % 4 === 3 ? 'DECLINED' : 'APPROVED',
  failureReason: i % 4 === 3 ? 'Card declined by issuer (simulated)' : null,
  createdAt: new Date(Date.now() - i * 5400_000).toISOString(),
}));

interface PaymentRow { orderId: string; customerId: string; amount: number; status: string; failureReason: string | null; createdAt: string; }

export default function PaymentsPage() {
  const toast = useToast();
  const stats = useApi('/api/payments/stats', () => ({ approved: 7, declined: 3 }));
  const [busy, setBusy] = useState(false);

  async function simulate(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = new FormData(e.currentTarget);
    setBusy(true);
    try {
      await apiFetch('/api/payments/simulate', {
        method: 'POST',
        body: JSON.stringify({
          orderId: crypto.randomUUID(),
          customerId: form.get('customerId'),
          amount: Number(form.get('amount')),
        }),
        headers: { 'Idempotency-Key': `pay-${Date.now()}` },
      });
      toast.push('Payment simulated against the backend', 'success');
      stats.refresh();
    } catch {
      toast.push('Backend offline — simulation NOT executed', 'error');
    } finally {
      setBusy(false);
    }
  }

  if (stats.loading) return <LoadingState />;

  const columns: Column<PaymentRow>[] = [
    { key: 'orderId', header: 'Order' },
    { key: 'customerId', header: 'Customer' },
    { key: 'amount', header: 'Amount', render: (r) => `$${Number(r.amount).toFixed(2)}` },
    { key: 'status', header: 'Result', render: (r) => <StatusBadge status={r.status} /> },
    { key: 'failureReason', header: 'Reason' },
    { key: 'createdAt', header: 'Processed', render: (r) => new Date(r.createdAt).toLocaleString() },
  ];

  return (
    <div>
      <PageHeader title="Payment simulation" subtitle="Simulated authorization with per-order idempotency; declines exercise saga compensation." />
      <div className="mb-6"><DemoBadge mode={stats.mode} /></div>

      <div className="mb-6 grid gap-4 sm:grid-cols-2">
        <StatCard label="Approved" value={stats.data?.approved ?? '—'} tone="good" />
        <StatCard label="Declined" value={stats.data?.declined ?? '—'} tone="bad" />
      </div>

      <form onSubmit={simulate} className="glass-card mb-6 grid gap-4 p-5 sm:grid-cols-4">
        <input name="customerId" defaultValue="customer-1" aria-label="Customer" required
          className="rounded-xl border border-white/10 bg-navy-850 px-3 py-2 text-sm text-slate-200" />
        <input name="amount" type="number" step="0.01" min="0.01" defaultValue="49.99" aria-label="Amount" required
          className="rounded-xl border border-white/10 bg-navy-850 px-3 py-2 text-sm text-slate-200" />
        <p className="self-center text-xs text-slate-500">Amounts &gt; 999.99 or whole dollars are declined (test heuristic).</p>
        <button disabled={busy} className="rounded-xl bg-gradient-to-r from-accent-blue to-accent-violet px-4 py-2 text-sm font-medium text-white disabled:opacity-60">
          {busy ? 'Processing…' : 'Run simulation'}
        </button>
      </form>

      <DataTable rows={demoPayments} columns={columns} searchPlaceholder="Filter payments…" emptyLabel="No payments simulated yet." />
    </div>
  );
}
