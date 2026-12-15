'use client';

import { motion } from 'framer-motion';
import { AlertTriangle, Inbox } from 'lucide-react';
import { useMemo, useState, type ReactNode } from 'react';

export function PageHeader({ title, subtitle }: { title: string; subtitle?: string }) {
  return (
    <div className="mb-8">
      <h1 className="text-2xl font-semibold tracking-tight text-white">{title}</h1>
      {subtitle ? <p className="mt-1 text-sm text-slate-400">{subtitle}</p> : null}
    </div>
  );
}

export function DemoBadge({ mode }: { mode: 'live' | 'demo' }) {
  return mode === 'demo' ? (
    <span className="rounded-full border border-amber-400/40 bg-amber-400/10 px-2.5 py-0.5 text-[11px] font-medium text-amber-300">
      SAMPLE / DEMO DATA — backend offline
    </span>
  ) : (
    <span className="rounded-full border border-emerald-400/40 bg-emerald-400/10 px-2.5 py-0.5 text-[11px] font-medium text-emerald-300">
      LIVE DATA
    </span>
  );
}

export function StatCard({
  label,
  value,
  hint,
  tone = 'default',
}: {
  label: string;
  value: string | number;
  hint?: string;
  tone?: 'default' | 'good' | 'warn' | 'bad';
}) {
  const tones: Record<string, string> = {
    default: 'text-white',
    good: 'text-emerald-400',
    warn: 'text-amber-400',
    bad: 'text-rose-400',
  };
  return (
    <motion.div initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} className="glass-card p-5">
      <p className="text-xs uppercase tracking-wider text-slate-500">{label}</p>
      <p className={`mt-2 text-2xl font-semibold ${tones[tone]}`}>{value}</p>
      {hint ? <p className="mt-1 text-xs text-slate-500">{hint}</p> : null}
    </motion.div>
  );
}

export function StatusBadge({ status }: { status: string }) {
  const map: Record<string, string> = {
    UP: 'bg-emerald-400/10 text-emerald-300 border-emerald-400/40',
    CONFIRMED: 'bg-emerald-400/10 text-emerald-300 border-emerald-400/40',
    APPROVED: 'bg-emerald-400/10 text-emerald-300 border-emerald-400/40',
    CLOSED: 'bg-slate-400/10 text-slate-300 border-slate-400/40',
    DEGRADED: 'bg-amber-400/10 text-amber-300 border-amber-400/40',
    CONFIRMING_PAYMENT: 'bg-sky-400/10 text-sky-300 border-sky-400/40',
    CONFIRMING_INVENTORY: 'bg-violet-400/10 text-violet-300 border-violet-400/40',
    HALF_OPEN: 'bg-amber-400/10 text-amber-300 border-amber-400/40',
    OPEN: 'bg-rose-400/10 text-rose-300 border-rose-400/40',
    DOWN: 'bg-rose-400/10 text-rose-300 border-rose-400/40',
    CANCELLED: 'bg-rose-400/10 text-rose-300 border-rose-400/40',
    DECLINED: 'bg-rose-400/10 text-rose-300 border-rose-400/40',
  };
  return (
    <span className={`rounded-full border px-2.5 py-0.5 text-[11px] font-medium ${map[status] ?? map.CLOSED}`}>
      {status}
    </span>
  );
}

export interface Column<T> {
  key: keyof T & string;
  header: string;
  render?: (row: T) => ReactNode;
}

export function DataTable<T extends Record<string, any>>({
  rows,
  columns,
  searchPlaceholder = 'Search…',
  emptyLabel = 'No records yet.',
}: {
  rows: T[];
  columns: Column<T>[];
  searchPlaceholder?: string;
  emptyLabel?: string;
}) {
  const [q, setQ] = useState('');
  const filtered = useMemo(
    () => rows.filter((r) => JSON.stringify(r).toLowerCase().includes(q.toLowerCase())),
    [rows, q],
  );
  return (
    <div className="glass-card overflow-hidden">
      <div className="border-b border-white/5 p-3">
        <input
          value={q}
          onChange={(e) => setQ(e.target.value)}
          placeholder={searchPlaceholder}
          aria-label="Filter table rows"
          className="w-full rounded-xl border border-white/10 bg-navy-850 px-3 py-2 text-sm text-slate-200 placeholder:text-slate-600 focus:border-accent-blue/60 focus:outline-none"
        />
      </div>
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead>
            <tr className="text-[11px] uppercase tracking-wider text-slate-500">
              {columns.map((c) => (
                <th key={c.key} className="px-4 py-3 font-medium">{c.header}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {filtered.length === 0 ? (
              <tr>
                <td colSpan={columns.length} className="px-4 py-12 text-center text-slate-500">
                  <Inbox className="mx-auto mb-2 h-6 w-6 opacity-60" />
                  {emptyLabel}
                </td>
              </tr>
            ) : (
              filtered.map((row, i) => (
                <tr key={i} className="border-t border-white/5 hover:bg-white/[0.03]">
                  {columns.map((c) => (
                    <td key={c.key} className="px-4 py-3 text-slate-300">
                      {c.render ? c.render(row) : String(row[c.key] ?? '—')}
                    </td>
                  ))}
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function LoadingState() {
  return (
    <div className="glass-card flex h-64 items-center justify-center">
      <div className="h-8 w-8 animate-spin rounded-full border-2 border-accent-blue border-t-transparent" />
    </div>
  );
}

export function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="glass-card flex h-64 flex-col items-center justify-center gap-3 text-center">
      <AlertTriangle className="h-8 w-8 text-amber-400" />
      <p className="text-sm text-slate-400">{message}</p>
      {onRetry ? (
        <button
          onClick={onRetry}
          className="rounded-xl border border-accent-blue/40 bg-accent-blue/10 px-4 py-2 text-sm text-sky-300 hover:bg-accent-blue/20"
        >
          Retry
        </button>
      ) : null}
    </div>
  );
}

export function ChartFrame({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="glass-card p-5">
      <p className="mb-4 text-sm font-medium text-slate-300">{title}</p>
      {children}
    </div>
  );
}
