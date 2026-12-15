'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { useState } from 'react';
import {
  Activity, Bell, Boxes, CircuitBoard, FileText, Gauge, GitBranch, Layers,
  LayoutDashboard, Menu, Moon, Package, RadioTower, ScrollText, ServerCog,
  Settings, ShieldCheck, ShoppingCart, Sun, X,
} from 'lucide-react';

const NAV = [
  {
    group: 'Overview',
    items: [
      { href: '/dashboard', label: 'Main dashboard', icon: LayoutDashboard },
      { href: '/services', label: 'Service health', icon: Activity },
      { href: '/architecture', label: 'Architecture', icon: Layers },
    ],
  },
  {
    group: 'Business',
    items: [
      { href: '/orders', label: 'Orders', icon: ShoppingCart },
      { href: '/inventory', label: 'Inventory', icon: Boxes },
      { href: '/payments', label: 'Payment simulation', icon: Package },
    ],
  },
  {
    group: 'Event streaming',
    items: [
      { href: '/events', label: 'Events', icon: RadioTower },
      { href: '/consumers', label: 'Consumers', icon: CircuitBoard },
    ],
  },
  {
    group: 'Reliability',
    items: [
      { href: '/reliability', label: 'Reliability', icon: Activity },
      { href: '/circuit-breakers', label: 'Circuit breakers', icon: CircuitBoard },
      { href: '/performance', label: 'Performance', icon: Gauge },
    ],
  },
  {
    group: 'Infrastructure',
    items: [
      { href: '/infrastructure', label: 'Infrastructure', icon: ServerCog },
      { href: '/kubernetes', label: 'Kubernetes', icon: GitBranch },
    ],
  },
  {
    group: 'Operations',
    items: [
      { href: '/logs', label: 'Logs & tracing', icon: ScrollText },
      { href: '/alerts', label: 'Alerts & incidents', icon: Bell },
      { href: '/security', label: 'Security', icon: ShieldCheck },
      { href: '/settings', label: 'Settings', icon: Settings },
      { href: '/docs', label: 'Documentation', icon: FileText },
    ],
  },
];

export function Shell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const [open, setOpen] = useState(false);
  const [dark, setDark] = useState(true);

  function toggleTheme() {
    setDark((d) => {
      const next = !d;
      document.documentElement.classList.toggle('light', !next);
      document.documentElement.classList.toggle('dark', next);
      return next;
    });
  }

  return (
    <div className="min-h-screen bg-navy-950 bg-radial-fade">
      <div className="flex">
        <aside
          className={`fixed inset-y-0 left-0 z-40 w-64 transform border-r border-white/10 bg-navy-900/80 backdrop-blur-xl transition-transform lg:translate-x-0 ${
            open ? 'translate-x-0' : '-translate-x-full'
          }`}
        >
          <div className="flex items-center justify-between px-5 py-5">
            <Link href="/" className="text-lg font-semibold tracking-tight">
              <span className="premium-gradient-text">NEXUS</span>GRID
            </Link>
            <button className="lg:hidden" aria-label="Close menu" onClick={() => setOpen(false)}>
              <X className="h-5 w-5" />
            </button>
          </div>
          <nav className="h-[calc(100vh-80px)] overflow-y-auto px-3 pb-6">
            {NAV.map((section) => (
              <div key={section.group} className="mb-5">
                <p className="px-3 pb-1 text-[11px] uppercase tracking-widest text-slate-500">
                  {section.group}
                </p>
                {section.items.map((item) => {
                  const Icon = item.icon;
                  const active = pathname === item.href;
                  return (
                    <Link
                      key={item.href}
                      href={item.href}
                      onClick={() => setOpen(false)}
                      className={`mb-0.5 flex items-center gap-3 rounded-xl px-3 py-2 text-sm transition-colors ${
                        active
                          ? 'bg-gradient-to-r from-accent-blue/25 to-accent-violet/25 text-white'
                          : 'text-slate-400 hover:bg-white/5 hover:text-slate-200'
                      }`}
                    >
                      <Icon className="h-4 w-4 shrink-0" />
                      {item.label}
                    </Link>
                  );
                })}
              </div>
            ))}
          </nav>
        </aside>

        <div className="min-w-0 flex-1 lg:pl-64">
          <header className="sticky top-0 z-30 flex items-center justify-between border-b border-white/10 bg-navy-900/60 px-4 py-3 backdrop-blur-xl lg:px-8">
            <button
              className="rounded-lg p-2 hover:bg-white/5 lg:hidden"
              aria-label="Open menu"
              onClick={() => setOpen(true)}
            >
              <Menu className="h-5 w-5" />
            </button>
            <p className="hidden text-sm text-slate-400 lg:block">
              Enterprise Distributed Systems Reliability &amp; Scalability Platform
            </p>
            <div className="flex items-center gap-3">
              <button
                onClick={toggleTheme}
                className="rounded-lg p-2 hover:bg-white/5"
                aria-label="Toggle color theme"
              >
                {dark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
              </button>
              <span className="rounded-full border border-accent-violet/40 bg-accent-violet/10 px-3 py-1 text-xs text-violet-300">
                demo-user
              </span>
            </div>
          </header>
          <main className="mx-auto max-w-7xl px-4 py-8 lg:px-8">{children}</main>
        </div>
      </div>
    </div>
  );
}
