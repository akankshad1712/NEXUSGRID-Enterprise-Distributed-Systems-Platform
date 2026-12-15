'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useState } from 'react';
import { login, persistSession } from '@/lib/auth';
import { useToast } from '@/components/Toast';

export default function LoginPage() {
  const router = useRouter();
  const { push } = useToast();
  const [username, setUsername] = useState('admin');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    const session = await login(username, password);
    persistSession(session);
    push(
      session.demo
        ? 'Signed in with a DEMO session — Keycloak offline'
        : 'Signed in against Keycloak',
      session.demo ? 'info' : 'success',
    );
    router.push('/dashboard');
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-navy-950 bg-radial-fade px-6">
      <div className="w-full max-w-sm">
        <p className="mb-8 text-center text-xl font-semibold tracking-tight">
          <span className="premium-gradient-text">NEXUS</span>GRID
        </p>
        <form onSubmit={onSubmit} className="glass-card space-y-5 p-8">
          <div>
            <h1 className="text-lg font-semibold text-white">Sign in</h1>
            <p className="mt-1 text-xs text-slate-500">
              Keycloak realm <code className="text-slate-400">nexusgrid</code> — roles ADMIN /
              OPERATOR / CUSTOMER. If Keycloak is offline a labelled demo session opens instead.
            </p>
          </div>

          <label className="block text-sm">
            <span className="mb-1 block text-slate-400">Username</span>
            <input
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              autoComplete="username"
              required
              className="w-full rounded-xl border border-white/10 bg-navy-850 px-3 py-2 text-slate-200 focus:border-accent-blue/60 focus:outline-none"
            />
          </label>

          <label className="block text-sm">
            <span className="mb-1 block text-slate-400">Password</span>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete="current-password"
              required
              className="w-full rounded-xl border border-white/10 bg-navy-850 px-3 py-2 text-slate-200 focus:border-accent-blue/60 focus:outline-none"
            />
          </label>

          <button
            type="submit"
            disabled={busy}
            className="w-full rounded-xl bg-gradient-to-r from-accent-blue to-accent-violet px-4 py-2.5 font-medium text-white disabled:opacity-60"
          >
            {busy ? 'Signing in…' : 'Continue'}
          </button>

          <p className="text-center text-xs text-slate-500">
            Local realm users: admin / operator / customer (see infrastructure/keycloak)
          </p>
        </form>
        <p className="mt-6 text-center text-xs text-slate-600">
          <Link href="/" className="hover:text-slate-400">← Back to landing page</Link>
        </p>
      </div>
    </div>
  );
}
