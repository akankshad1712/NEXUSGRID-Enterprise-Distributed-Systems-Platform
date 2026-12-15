'use client';

import { useState } from 'react';
import { PageHeader } from '@/components/ui';
import { useToast } from '@/components/Toast';

export default function SettingsPage() {
  const toast = useToast();
  const [prefs, setPrefs] = useState({ autoRefresh: true, demoFallback: true, darkTheme: true, latencyAlertMs: 1000 });

  function save() {
    window.localStorage.setItem('nexusgrid.prefs', JSON.stringify(prefs));
    toast.push('Preferences saved to this browser', 'success');
  }

  const toggles: [keyof typeof prefs, string][] = [
    ['autoRefresh', 'Auto-refresh live panels every 15 s'],
    ['demoFallback', 'Show labelled demo data when the backend is offline'],
    ['darkTheme', 'Prefer the dark enterprise theme'],
  ];

  return (
    <div className="max-w-2xl">
      <PageHeader title="System settings" subtitle="Console preferences — persisted locally; platform settings live in application.yml per service." />
      <div className="glass-card space-y-5 p-6">
        {toggles.map(([key, label]) => (
          <label key={key} className="flex cursor-pointer items-center justify-between text-sm text-slate-300">
            <span>{label}</span>
            <input
              type="checkbox"
              checked={prefs[key] as boolean}
              onChange={(e) => setPrefs((p) => ({ ...p, [key]: e.target.checked }))}
              className="h-4 w-4 accent-violet-500"
            />
          </label>
        ))}
        <label className="block text-sm text-slate-300">
          <span className="mb-1 block">Latency alert threshold (ms)</span>
          <input
            type="number"
            min={100}
            step={100}
            value={prefs.latencyAlertMs}
            onChange={(e) => setPrefs((p) => ({ ...p, latencyAlertMs: Number(e.target.value) }))}
            className="w-40 rounded-xl border border-white/10 bg-navy-850 px-3 py-2 text-slate-200"
          />
        </label>
        <button onClick={save} className="rounded-xl bg-gradient-to-r from-accent-blue to-accent-violet px-5 py-2 text-sm font-medium text-white">
          Save preferences
        </button>
      </div>
    </div>
  );
}
