'use client';

import { PageHeader } from '@/components/ui';

const DOC_LINKS = [
  { title: 'System design', body: 'Service boundaries, data ownership, layering and technology decisions.', path: 'docs/architecture/system-design.md' },
  { title: 'Data flow', body: 'Request/event paths across gateway, services, Kafka and databases.', path: 'docs/architecture/data-flow.md' },
  { title: 'Reliability', body: 'Outbox, saga, idempotency, circuit breakers, retries and DLQs.', path: 'docs/architecture/reliability.md' },
  { title: 'Security', body: 'Keycloak realm, JWT validation, RBAC matrix and secret handling.', path: 'docs/architecture/security.md' },
  { title: 'API reference', body: 'Endpoint catalogue with request/response examples.', path: 'docs/API.md' },
  { title: 'Runbooks', body: 'Step-by-step operational recovery procedures.', path: 'docs/runbooks/' },
  { title: 'ADRs', body: 'Architecture decision records with trade-offs.', path: 'docs/adr/' },
  { title: 'Benchmarks', body: 'k6 performance results and fault-injection reports.', path: 'docs/benchmarks/' },
];

export default function DocsPage() {
  return (
    <div>
      <PageHeader title="Documentation" subtitle="The engineering documentation shipped in this repository — open the files directly for full detail." />
      <div className="grid gap-5 md:grid-cols-2">
        {DOC_LINKS.map((d) => (
          <div key={d.title} className="glass-card p-6">
            <h3 className="font-medium text-white">{d.title}</h3>
            <p className="mt-1 text-sm text-slate-400">{d.body}</p>
            <p className="mt-3 font-mono text-xs text-accent-blue">{d.path}</p>
          </div>
        ))}
      </div>
    </div>
  );
}
