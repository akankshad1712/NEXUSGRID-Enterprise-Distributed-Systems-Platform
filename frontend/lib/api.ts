'use client';

/**
 * API client with automatic demo fallback.
 *
 * Live endpoints are attempted first. If the backend is unreachable the client
 * falls back to clearly-labelled demo data so every screen remains usable
 * offline. `lastMode` records whether the latest fetch was live or demo.
 */

export type FetchMode = 'live' | 'demo';

export interface ApiResult<T> {
  data: T;
  mode: FetchMode;
}

const BASE = process.env.NEXT_PUBLIC_API_BASE_URL ?? 'http://localhost:8080';

function authHeaders(): Record<string, string> {
  const token = typeof window !== 'undefined' ? window.localStorage.getItem('nexusgrid.token') : null;
  return token ? { Authorization: `Bearer ${token}` } : {};
}

export async function apiFetch<T>(path: string, init?: RequestInit): Promise<ApiResult<T>> {
  const url = path.startsWith('http') ? path : `${BASE}${path}`;
  try {
    const res = await fetch(url, {
      ...init,
      headers: {
        'Content-Type': 'application/json',
        ...authHeaders(),
        ...(init?.headers ?? {}),
      },
      cache: 'no-store',
      signal: AbortSignal.timeout(4000),
    });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return { data: (await res.json()) as T, mode: 'live' };
  } catch {
    throw new Error('backend-unreachable');
  }
}

/** Fetch with demo fallback — the workhorse used by all screens. */
export async function fetchWithFallback<T>(path: string, demo: () => T): Promise<ApiResult<T>> {
  try {
    return await apiFetch<T>(path);
  } catch {
    return { data: demo(), mode: 'demo' };
  }
}
