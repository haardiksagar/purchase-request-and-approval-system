import { createContext, useCallback, useContext, useState, type ReactNode } from 'react';
import { ApiError } from '../lib/api';
import { friendlyErrorMessage } from '../lib/errorMessages';

type ToastVariant = 'success' | 'error' | 'info';

interface ToastItem {
  id: number;
  variant: ToastVariant;
  message: string;
}

interface ToastContextValue {
  showToast: (message: string, variant?: ToastVariant) => void;
  handleApiError: (err: unknown, refetch?: () => Promise<void>) => boolean;
}

const ToastContext = createContext<ToastContextValue | null>(null);

const VARIANT_STYLES: Record<ToastVariant, string> = {
  success: 'border-emerald-200 bg-emerald-50 text-emerald-900',
  error:   'border-red-200 bg-red-50 text-red-800',
  info:    'border-slate-200 bg-white text-slate-800',
};

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<ToastItem[]>([]);

  const dismiss = useCallback((id: number) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const showToast = useCallback((message: string, variant: ToastVariant = 'info') => {
    const id = Date.now() + Math.random();
    setToasts((prev) => [...prev, { id, variant, message }]);
    setTimeout(() => dismiss(id), 4500);
  }, [dismiss]);

  const handleApiError = useCallback(
    (err: unknown, refetch?: () => Promise<void>): boolean => {
      if (err instanceof ApiError && (err.status === 403 || err.status === 409)) {
        showToast(friendlyErrorMessage(err), 'error');
        if (refetch) void refetch();
        return true;
      }
      return false;
    },
    [showToast]
  );

  return (
    <ToastContext value={{ showToast, handleApiError }}>
      {children}

      <div
        aria-live="polite"
        className="pointer-events-none fixed right-4 top-4 z-50 flex w-full max-w-sm flex-col gap-2"
      >
        {toasts.map((t) => (
          <div
            key={t.id}
            className={`pointer-events-auto flex items-start justify-between gap-3 rounded-lg border px-4 py-3 text-sm shadow-md ${VARIANT_STYLES[t.variant]}`}
          >
            <span>{t.message}</span>
            <button
              onClick={() => dismiss(t.id)}
              className="text-xs opacity-60 hover:opacity-100"
              aria-label="Dismiss"
            >
              ✕
            </button>
          </div>
        ))}
      </div>
    </ToastContext>
  );
}

export function useToast() {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error('useToast must be used inside ToastProvider');
  return ctx;
}
