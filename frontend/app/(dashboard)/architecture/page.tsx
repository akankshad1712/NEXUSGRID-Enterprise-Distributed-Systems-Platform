'use client';

import { PageHeader, DemoBadge } from '@/components/ui';

const FLOW = [
  { step: '1', actor: 'Client → API Gateway', body: 'JWT validated at the edge; correlation ID injected; circuit breakers and rate limits applied per route.' },
  { step: '2', actor: 'Order Service', body: 'Order persisted in PostgreSQL; OrderCreatedEvent written to the transactional outbox in the same DB commit.' },
  { step: '3', actor: 'Outbox Publisher', body: 'Background scheduler drains unpublished outbox rows to Kafka with retries and a poison-pill attempt cap.' },
  { step: '4', actor: 'Inventory Service', body: 'Idempotent consumer reserves stock under a pessimistic row lock; publishes RESERVED or RESERVE_FAILED.' },
  { step: '5', actor: 'Payment Service', body: 'Simulated authorization with its own idempotency guard; publishes PAYMENT_PROCESSED (APPROVED/DECLINED).' },
  { step: '6', actor: 'Order Service (saga state machine)', body: 'CONFIRMED or CANCELLED terminal state reached; ORDER_CANCELLED triggers inventory compensation (release).' },
  { step: '7', actor: 'Notification Service', body: 'Consumes ORDER_CONFIRMED / ORDER_CANCELLED and emits customer notifications.' },
];

export default function ArchitecturePage() {
  return (
    <div>
      <PageHeader title="Distributed architecture" subtitle="Request/event flow across the five services and the Kafka backbone." />
      <div className="mb-6"><DemoBadge mode="demo" /></div>

      <div className="glass-card mb-8 p-6">
        <svg viewBox="0 0 900 380" className="w-full" role="img" aria-label="Service topology diagram">
          <defs>
            <marker id="arr" markerWidth="8" markerHeight="8" refX="6" refY="3" orient="auto">
              <path d="M0,0 L0,6 L7,3 z" fill="#64748b" />
            </marker>
          </defs>
          {[
            { x: 30,  y: 160, label: 'Client', sub: 'JWT' },
            { x: 160, y: 160, label: 'Gateway', sub: ':8080' },
            { x: 330, y: 40,  label: 'Order', sub: ':8081' },
            { x: 330, y: 160, label: 'Kafka', sub: ':9092' },
            { x: 330, y: 280, label: 'Inventory', sub: ':8082' },
            { x: 620, y: 40,  label: 'Payment', sub: ':8083' },
            { x: 620, y: 280, label: 'Notification', sub: ':8084' },
          ].map((n) => (
            <g key={n.label}>
              <rect x={n.x} y={n.y} width="120" height="52" rx="12" fill="#0f172a" stroke="#263a5f" />
              <text x={n.x + 60} y={n.y + 22} textAnchor="middle" fill="#e2e8f0" fontSize="13">{n.label}</text>
              <text x={n.x + 60} y={n.y + 40} textAnchor="middle" fill="#64748b" fontSize="10">{n.sub}</text>
            </g>
          ))}
          <line x1="150" y1="186" x2="160" y2="186" stroke="#64748b" markerEnd="url(#arr)" />
          <line x1="280" y1="175" x2="330" y2="75"  stroke="#64748b" markerEnd="url(#arr)" />
          <line x1="390" y1="92"  x2="390" y2="160" stroke="#8b5cf6" markerEnd="url(#arr)" />
          <line x1="390" y1="212" x2="390" y2="280" stroke="#8b5cf6" markerEnd="url(#arr)" />
          <line x1="450" y1="66"  x2="620" y2="66"  stroke="#8b5cf6" markerEnd="url(#arr)" />
          <line x1="450" y1="306" x2="620" y2="306" stroke="#8b5cf6" markerEnd="url(#arr)" />
          <text x="452" y="150" fill="#8b5cf6" fontSize="10">outbox → topics</text>
        </svg>
      </div>

      <ol className="space-y-4">
        {FLOW.map((f) => (
          <li key={f.step} className="glass-card flex gap-4 p-5">
            <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-accent-blue/30 to-accent-violet/30 font-mono text-xs text-sky-300">
              {f.step}
            </span>
            <div>
              <p className="font-medium text-white">{f.actor}</p>
              <p className="mt-1 text-sm text-slate-400">{f.body}</p>
            </div>
          </li>
        ))}
      </ol>
    </div>
  );
}
