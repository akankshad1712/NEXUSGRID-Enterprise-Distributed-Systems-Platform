'use client';

import { useState } from 'react';
import { useApi } from '@/lib/useApi';
import { demoOrders } from '@/lib/demo-data';
import { DataTable, DemoBadge, LoadingState, PageHeader, StatusBadge, type Column } from '@/components/ui';
import { useToast } from '@/components/Toast';
import { apiFetch } from '@/lib/api';

interface OrderRow {
  orderId: string; customerId: string; sku: string;
  quantity: number; amount: number; status: string; createdAt: string;
}

export default function OrdersPage() {
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const result = useApi<{ content?: OrderRow[] } | OrderRow[]>('/api/orders?size=50', () => demoOrders as unknown as any);

  async function createOrder(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = new FormData(e.currentTarget);
    const key = `ui-${Date.now()}`;
    setBusy(true);
    try {
      await apiFetch('/api/orders', {
        method: 'POST',
        body: JSON.stringify({
          customerId: form.get('customerId'),
          sku: form.get('sku'),
          quantity: Number(form.get('quantity')),
          amount: Number(form.get('amount')),
        }),
        headers: { 'Idempotency-Key': key },
      });
      toast.push(`Order submitted (key ${key})`, 'success');
      result.refresh();
    } catch {
      toast.push('Backend offline — order NOT submitted (demo form)', 'error');
    } finally {
      setBusy(false);
    }
  }

  if (result.loading && !result.data) return <LoadingState />;

  const raw = result.data as any;
  const rows: OrderRow[] = Array.isArray(raw) ? raw : (raw?.content ?? demoOrders);

  const columns: Column<OrderRow>[] = [
    { key: 'orderId', header: 'Order ID' },
    { key: 'customerId', header: 'Customer' },
    { key: 'sku', header: 'SKU' },
    { key: 'quantity', header: 'Qty' },
    { key: 'amount', header: 'Amount', render: (r) => `$${Number(r.amount).toFixed(2)}` },
    { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    { key: 'createdAt', header: 'Created', render: (r) => new Date(r.createdAt).toLocaleString() },
  ];

  return (
    <div>
      <PageHeader title="Order management" subtitle="Create orders (idempotent) and inspect the saga lifecycle of each order." />
      <div className="mb-6"><DemoBadge mode={result.mode} /></div>

      <form onSubmit={createOrder} className="glass-card mb-6 grid gap-4 p-5 sm:grid-cols-5">
        <input name="customerId" defaultValue="customer-1" required aria-label="Customer ID"
          className="rounded-xl border border-white/10 bg-navy-850 px-3 py-2 text-sm text-slate-200" />
        <input name="sku" defaultValue="SKU-001" required aria-label="SKU"
          className="rounded-xl border border-white/10 bg-navy-850 px-3 py-2 text-sm text-slate-200" />
        <input name="quantity" type="number" min="1" defaultValue="1" required aria-label="Quantity"
          className="rounded-xl border border-white/10 bg-navy-850 px-3 py-2 text-sm text-slate-200" />
        <input name="amount" type="number" step="0.01" min="0.01" defaultValue="19.99" required aria-label="Amount"
          className="rounded-xl border border-white/10 bg-navy-850 px-3 py-2 text-sm text-slate-200" />
        <button disabled={busy} className="rounded-xl bg-gradient-to-r from-accent-blue to-accent-violet px-4 py-2 text-sm font-medium text-white disabled:opacity-60">
          {busy ? 'Submitting…' : 'Create order'}
        </button>
      </form>

      <DataTable rows={rows} columns={columns} searchPlaceholder="Filter orders by customer, SKU or status…" emptyLabel="No orders yet — create the first one above." />
    </div>
  );
}
