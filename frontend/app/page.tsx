'use client';

import Link from 'next/link';
import { motion } from 'framer-motion';
import { ArrowRight, Boxes, Gauge, RadioTower, ShieldCheck } from 'lucide-react';

const FEATURES = [
  { icon: RadioTower, title: 'Event-driven core', body: 'Kafka topics, consumer groups, retry topics and dead-letter queues with idempotent consumers.' },
  { icon: ShieldCheck, title: 'Saga orchestration', body: 'Order → inventory reservation → simulated payment authorization with automatic compensation.' },
  { icon: Boxes, title: 'Transactional outbox', body: 'Business writes and event publishes share one database transaction — no lost events.' },
  { icon: Gauge, title: 'Full observability', body: 'Prometheus metrics, Grafana dashboards, Jaeger tracing and structured JSON logs.' },
];

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-navy-950 bg-radial-fade">
      <header className="mx-auto flex max-w-6xl items-center justify-between px-6 py-6">
        <p className="text-lg font-semibold tracking-tight">
          <span className="premium-gradient-text">NEXUS</span>GRID
        </p>
        <nav className="flex items-center gap-4 text-sm">
          <Link href="/docs" className="text-slate-400 hover:text-slate-200">Docs</Link>
          <Link
            href="/login"
            className="rounded-xl border border-accent-blue/40 bg-accent-blue/10 px-4 py-2 font-medium text-sky-300 transition-colors hover:bg-accent-blue/20"
          >
            Sign in
          </Link>
        </nav>
      </header>

      <section className="mx-auto max-w-6xl px-6 pb-20 pt-16 text-center lg:pt-24">
        <motion.div initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.5 }}>
          <p className="mb-4 inline-block rounded-full border border-accent-violet/40 bg-accent-violet/10 px-4 py-1 text-xs text-violet-300">
            Enterprise Distributed Systems Reliability &amp; Scalability Platform
          </p>
          <h1 className="mx-auto max-w-3xl text-4xl font-semibold leading-tight tracking-tight text-white lg:text-6xl">
            Reliability engineering for <span className="premium-gradient-text">distributed order flows</span>
          </h1>
          <p className="mx-auto mt-6 max-w-2xl text-slate-400">
            Five Spring Boot services, Kafka event streaming, transactional outbox delivery, saga
            compensation, circuit breakers and a complete observability stack — with a live
            operations console on top.
          </p>
          <div className="mt-10 flex items-center justify-center gap-4">
            <Link
              href="/login"
              className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-accent-blue to-accent-violet px-6 py-3 font-medium text-white shadow-glass transition-transform hover:scale-[1.02]"
            >
              Open the console <ArrowRight className="h-4 w-4" />
            </Link>
            <Link
              href="/docs"
              className="rounded-xl border border-white/15 px-6 py-3 font-medium text-slate-300 hover:bg-white/5"
            >
              Read the architecture
            </Link>
          </div>
        </motion.div>

        <div className="mt-20 grid gap-5 md:grid-cols-2 lg:grid-cols-4">
          {FEATURES.map((f, i) => (
            <motion.div
              key={f.title}
              initial={{ opacity: 0, y: 14 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 0.1 + i * 0.08 }}
              className="glass-card p-6 text-left"
            >
              <f.icon className="mb-3 h-6 w-6 text-accent-blue" />
              <h3 className="mb-1.5 font-medium text-white">{f.title}</h3>
              <p className="text-sm text-slate-400">{f.body}</p>
            </motion.div>
          ))}
        </div>
      </section>

      <footer className="border-t border-white/5 py-8 text-center text-xs text-slate-600">
        NEXUSGRID — engineered by Akanksha Deshmukh · Java 21 · Spring Boot · Kafka · Kubernetes
      </footer>
    </div>
  );
}
