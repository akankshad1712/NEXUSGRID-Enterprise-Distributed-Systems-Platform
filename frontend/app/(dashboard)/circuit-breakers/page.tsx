'use client';

import { DataTable, DemoBadge, PageHeader, StatusBadge, type Column } from '@/components/ui';

interface BreakerRow { name: string; service: string; state: string; failureRate: string; slowCalls: string; notAllowed: number; }

const BREAKERS: BreakerRow[] = [
  { name: 'orderService',         service: 'api-gateway',    state: 'CLOSED',     failureRate: '0%',   slowCalls: '0%',   notAllowed: 0 },
  { name: 'inventoryService',     service: 'api-gateway',    state: 'CLOSED',     failureRate: '0%',   slowCalls: '0%',   notAllowed: 0 },
  { name: 'paymentService',       service: 'api-gateway',    state: 'CLOSED',     failureRate: '2%',   slowCalls: '1%',   notAllowed: 0 },
  { name: 'notificationService',  service: 'api-gateway',    state: 'CLOSED',     failureRate: '0%',   slowCalls: '0%',   notAllowed: 0 },
  { name: 'inventoryService',     service: 'order-service',  state: 'CLOSED',     failureRate: '0%',   slowCalls: '0%',   notAllowed: 0 },
  { name: 'paymentService',       service: 'order-service',  state: 'HALF_OPEN', failureRate: '48%',  slowCalls: '3%',   notAllowed: 2 },
];

export default function CircuitBreakersPage() {
  const columns: Column<BreakerRow>[] = [
    { key: 'name', header: 'Breaker' },
    { key: 'service', header: 'Residing in' },
    { key: 'state', header: 'State', render: (r) => <StatusBadge status={r.state} /> },
    { key: 'failureRate', header: 'Failure rate' },
    { key: 'slowCalls', header: 'Slow-call rate' },
    { key: 'notAllowed', header: 'Rejected calls' },
  ];

  return (
    <div>
      <PageHeader title="Circuit breaker status" subtitle="Resilience4j instances across gateway and service boundaries." />
      <div className="mb-6"><DemoBadge mode="demo" /></div>
      <p className="mb-4 text-xs text-slate-500">
        Live state: expose <code>resilience4j.circuitbreaker.instances.*.registerHealthIndicator=true</code> and
        read <code>/actuator/health</code> components for each instance — values below are a labelled snapshot.
      </p>
      <DataTable rows={BREAKERS} columns={columns} searchPlaceholder="Filter breakers…" />
    </div>
  );
}
