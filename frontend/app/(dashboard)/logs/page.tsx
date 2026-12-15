'use client';

import { DataTable, DemoBadge, PageHeader, type Column } from '@/components/ui';

interface LogRow { ts: string; service: string; level: string; traceId: string; message: string; }

const LOGS: LogRow[] = [
  { ts: '11:42:01.221', service: 'order-service',   level: 'INFO',  traceId: '4f92b7a1', message: 'Order created orderId=7f3c… customerId=customer-1 sku=SKU-001 qty=2' },
  { ts: '11:42:01.229', service: 'order-service',   level: 'DEBUG', traceId: '4f92b7a1', message: 'OutboxPublisher processing 1 events' },
  { ts: '11:42:01.238', service: 'inventory-service', level: 'INFO', traceId: '4f92b7a1', message: 'Inventory: processing reservation for orderId=7f3c… sku=SKU-001 qty=2' },
  { ts: '11:42:01.251', service: 'order-service',   level: 'INFO',  traceId: '4f92b7a1', message: 'Saga: inventory reserved for orderId=7f3c…' },
  { ts: '11:42:01.264', service: 'payment-service', level: 'INFO',  traceId: '4f92b7a1', message: 'Payment APPROVED orderId=7f3c… amount=49.99' },
  { ts: '11:42:01.270', service: 'order-service',   level: 'INFO',  traceId: '4f92b7a1', message: 'Order 7f3c… CONFIRMED' },
  { ts: '11:42:01.281', service: 'notification-service', level: 'INFO', traceId: '4f92b7a1', message: 'NOTIFICATION type=ORDER_CONFIRMED recipient=customer-1' },
  { ts: '11:43:10.502', service: 'order-service',   level: 'WARN',  traceId: '9a11c330', message: 'Order 21bd… cancelled: payment declined – Card declined by issuer (simulated)' },
];

export default function LogsPage() {
  const columns: Column<LogRow>[] = [
    { key: 'ts', header: 'Timestamp' },
    { key: 'service', header: 'Service' },
    {
      key: 'level', header: 'Level',
      render: (r) => (
        <span className={r.level === 'WARN' ? 'text-amber-400' : r.level === 'DEBUG' ? 'text-slate-500' : 'text-sky-300'}>
          {r.level}
        </span>
      ),
    },
    { key: 'traceId', header: 'Trace ID', render: (r) => <span className="font-mono text-xs">{r.traceId}</span> },
    { key: 'message', header: 'Message' },
  ];

  return (
    <div>
      <PageHeader title="Logs & tracing explorer" subtitle="Structured JSON log lines correlated by trace ID; open a trace in Jaeger (localhost:16686)." />
      <div className="mb-6"><DemoBadge mode="demo" /></div>
      <p className="mb-4 text-xs text-slate-500">
        Every service logs JSON with traceId/spanId MDC keys; the gateway injects X-Correlation-Id on each request.
      </p>
      <DataTable rows={LOGS} columns={columns} searchPlaceholder="Filter logs by service, level or trace…" />
    </div>
  );
}
