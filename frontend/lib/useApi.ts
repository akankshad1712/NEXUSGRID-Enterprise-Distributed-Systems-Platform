'use client';

import { useCallback, useEffect, useState } from 'react';
import { ApiResult, fetchWithFallback } from './api';

export interface UseApiState<T> {
  data: T | null;
  loading: boolean;
  mode: 'live' | 'demo';
  error: string | null;
  refresh: () => void;
}

export function useApi<T>(path: string, demo: () => T): UseApiState<T> {
  const [state, setState] = useState<Omit<UseApiState<T>, 'refresh'>>({
    data: null,
    loading: true,
    mode: 'demo',
    error: null,
  });

  const load = useCallback(async () => {
    setState((s) => ({ ...s, loading: true, error: null }));
    try {
      const result: ApiResult<T> = await fetchWithFallback(path, demo);
      setState({ data: result.data, loading: false, mode: result.mode, error: null });
    } catch (e) {
      setState({ data: demo(), loading: false, mode: 'demo', error: String(e) });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [path]);

  useEffect(() => {
    load();
    const timer = setInterval(load, 15_000); // live refresh
    return () => clearInterval(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [load]);

  return { ...state, refresh: load };
}
