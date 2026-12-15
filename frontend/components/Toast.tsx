'use client';

import { createContext, useCallback, useContext, useState } from 'react';

interface Toast {
  id: number;
  title: string;
  variant: 'success' | 'error' | 'info';
}

const ToastCtx = createContext<{ push: (title: string, variant?: Toast['variant']) => void }>({
  push: () => {},
});

export function ToastProvider({ children }: { children: React.ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);

  const push = useCallback((title: string, variant: Toast['variant'] = 'info') => {
    const id = Date.now() + Math.random();
    setToasts((t) => [...t, { id, title, variant }]);
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), 4000);
  }, []);

  return (
    <ToastCtx.Provider value={{ push }}>
      {children}
      <div aria-live="polite" className="fixed bottom-4 right-4 z-50 flex flex-col gap-2">
        {toasts.map((t) => (
          <div
            key={t.id}
            role="status"
            className={`glass-card px-4 py-3 text-sm ${
              t.variant === 'success'
                ? 'border-emerald-400/40 text-emerald-300'
                : t.variant === 'error'
                  ? 'border-rose-400/40 text-rose-300'
                  : 'border-accent-blue/40 text-sky-300'
            }`}
          >
            {t.title}
          </div>
        ))}
      </div>
    </ToastCtx.Provider>
  );
}

export const useToast = () => useContext(ToastCtx);
