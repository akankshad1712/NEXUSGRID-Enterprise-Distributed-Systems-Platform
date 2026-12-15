'use client';

import { DataTable, DemoBadge, PageHeader, StatCard, StatusBadge, type Column } from '@/components/ui';

interface RoleRow { role: string; scope: string; capabilities: string; state: string; }
interface AuditRow { actor: string; action: string; resource: string; result: string; }

const ROLES: RoleRow[] = [
  { role: 'ADMIN',    scope: 'all services',   capabilities: 'read/write + inventory seed',                 state: 'UP' },
  { role: 'OPERATOR', scope: 'all services',   capabilities: 'read/write business endpoints + monitoring',  state: 'UP' },
  { role: 'CUSTOMER', scope: 'orders/payments', capabilities: 'create orders, read own data',               state: 'UP' },
];

const AUDIT: AuditRow[] = [
  { actor: 'admin@nexusgrid.local',    action: 'INVENTORY_SEED', resource: '/api/inventory/seed',   result: '201' },
  { actor: 'operator@nexusgrid.local', action: 'ADJUST_STOCK',   resource: '/api/inventory/adjust', result: '200' },
  { actor: 'customer@nexusgrid.local', action: 'CREATE_ORDER',  resource: '/api/orders',           result: '201' },
  { actor: 'customer@nexusgrid.local', action: 'CREATE_ORDER',  resource: '/api/orders',           result: '200 (replayed)' },
];

export default function SecurityPage() {
  const roleCols: Column<RoleRow>[] = [
    { key: 'role', header: 'Realm role' },
    { key: 'scope', header: 'Scope' },
    { key: 'capabilities', header: 'Capabilities' },
    { key: 'state', header: 'Enforced', render: (r) => <StatusBadge status={r.state} /> },
  ];
  const auditCols: Column<AuditRow>[] = [
    { key: 'actor', header: 'Actor' },
    { key: 'action', header: 'Action' },
    { key: 'resource', header: 'Resource' },
    { key: 'result', header: 'Result' },
  ];

  return (
    <div>
      <PageHeader title="Security & access management" subtitle="Keycloak OIDC, JWT resource servers, method-level RBAC and audit trail." />
      <div className="mb-6"><DemoBadge mode="demo" /></div>

      <div className="mb-6 grid gap-4 sm:grid-cols-4">
        <StatCard label="Identity provider" value="Keycloak 26" />
        <StatCard label="Realm" value="nexusgrid" />
        <StatCard label="Roles enforced" value="3" tone="good" />
        <StatCard label="Committed secrets" value="0" tone="good" hint="secret.example.yaml is a template" />
      </div>

      <DataTable rows={ROLES} columns={roleCols} searchPlaceholder="Filter roles…" />

      <p className="mt-8 mb-3 text-sm font-medium text-slate-300">Audit trail (recent)</p>
      <DataTable rows={AUDIT} columns={auditCols} searchPlaceholder="Filter audit entries…" emptyLabel="No audited actions recorded yet." />
    </div>
  );
}
