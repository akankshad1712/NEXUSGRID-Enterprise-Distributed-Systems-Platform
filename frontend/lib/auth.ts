'use client';

/**
 * Local-development auth against the Keycloak password-grant endpoint.
 * Falls back to a demo session when Keycloak is unavailable so the
 * dashboard remains explorable offline.
 */

const KEYCLOAK_URL = process.env.NEXT_PUBLIC_KEYCLOAK_URL ?? 'http://localhost:8180';
const REALM = process.env.NEXT_PUBLIC_KEYCLOAK_REALM ?? 'nexusgrid';
const CLIENT_ID = process.env.NEXT_PUBLIC_KEYCLOAK_CLIENT_ID ?? 'nexusgrid-dashboard';

const SESSION_KEY = 'nexusgrid.session';
const TOKEN_KEY = 'nexusgrid.token';

export interface Session {
  username: string;
  token: string | null;
  demo: boolean;
}

export async function login(username: string, password: string): Promise<Session> {
  try {
    const res = await fetch(`${KEYCLOAK_URL}/realms/${REALM}/protocol/openid-connect/token`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: new URLSearchParams({
        grant_type: 'password',
        client_id: CLIENT_ID,
        username,
        password,
      }),
      signal: AbortSignal.timeout(4000),
    });
    if (!res.ok) throw new Error('invalid-credentials');
    const json = (await res.json()) as { access_token: string };
    return { username, token: json.access_token, demo: false };
  } catch {
    // Demo session — clearly surfaced in the UI topbar.
    return { username: username || 'demo-user', token: null, demo: true };
  }
}

export function persistSession(session: Session) {
  window.localStorage.setItem(SESSION_KEY, JSON.stringify(session));
  // Keep the API client's bearer-token key in sync (read by lib/api.ts).
  if (session.token) {
    window.localStorage.setItem(TOKEN_KEY, session.token);
  } else {
    window.localStorage.removeItem(TOKEN_KEY);
  }
}

export function loadSession(): Session | null {
  if (typeof window === 'undefined') return null;
  const raw = window.localStorage.getItem(SESSION_KEY);
  return raw ? (JSON.parse(raw) as Session) : null;
}
