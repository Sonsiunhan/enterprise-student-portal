"use client";

import {
  createContext,
  useCallback,
  useContext,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from "react";

export type ToastVariant = "success" | "error" | "info";

interface ToastEntry {
  id: number;
  variant: ToastVariant;
  title: string;
  message: string;
}

export interface ToastApi {
  show: (variant: ToastVariant, message: string, title?: string) => void;
  success: (message: string, title?: string) => void;
  error: (message: string, title?: string) => void;
  info: (message: string, title?: string) => void;
}

const NOOP_TOAST: ToastApi = {
  show: () => {},
  success: () => {},
  error: () => {},
  info: () => {},
};

const ToastContext = createContext<ToastApi>(NOOP_TOAST);

const TOAST_TTL_MS = 4200;

const DEFAULT_TITLES: Record<ToastVariant, string> = {
  success: "Thành công",
  error: "Có lỗi xảy ra",
  info: "Thông báo",
};

/**
 * Global floating toast stack anchored at the bottom-right so action feedback
 * never shifts main page boards.
 *
 * @author @Sonsiunhan
 */
export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<ToastEntry[]>([]);
  const seqRef = useRef(1);

  const dismiss = useCallback((id: number) => {
    setToasts((prev) => prev.filter((item) => item.id !== id));
  }, []);

  const show = useCallback(
    (variant: ToastVariant, message: string, title?: string) => {
      const trimmed = message.trim();
      if (!trimmed) return;
      const id = seqRef.current++;
      setToasts((prev) => [
        ...prev.slice(-3),
        {
          id,
          variant,
          title: title ?? DEFAULT_TITLES[variant],
          message: trimmed,
        },
      ]);
      window.setTimeout(() => dismiss(id), TOAST_TTL_MS);
    },
    [dismiss]
  );

  const api = useMemo<ToastApi>(
    () => ({
      show,
      success: (message, title) => show("success", message, title),
      error: (message, title) => show("error", message, title),
      info: (message, title) => show("info", message, title),
    }),
    [show]
  );

  return (
    <ToastContext.Provider value={api}>
      {children}
      <div
        aria-live="polite"
        className="pointer-events-none fixed right-4 bottom-4 z-[60] flex w-[calc(100vw-2rem)] max-w-sm flex-col gap-2.5 sm:right-6 sm:bottom-6"
      >
        {toasts.map((item) => {
          const isError = item.variant === "error";
          const isInfo = item.variant === "info";
          const accentBar = isError
            ? "bg-red-500"
            : isInfo
              ? "bg-ocean"
              : "bg-primary";
          const iconBg = isError
            ? "bg-red-50 text-red-600"
            : isInfo
              ? "bg-ocean-soft text-ocean"
              : "bg-primary-soft text-primary-soft-foreground";

          return (
            <div
              key={item.id}
              role={isError ? "alert" : "status"}
              className="animate-toast-in pointer-events-auto relative overflow-hidden rounded-2xl border border-white/90 bg-white/95 shadow-[0_16px_40px_rgba(19,73,121,0.18)] backdrop-blur-md"
            >
              <div className="flex items-start gap-3 px-4 py-3.5">
                <span
                  className={`mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-full text-xs font-bold ${iconBg}`}
                >
                  {isError ? "!" : isInfo ? "i" : "✓"}
                </span>
                <div className="min-w-0 flex-1">
                  <p className="text-xs font-bold text-ocean-dark">
                    {item.title}
                  </p>
                  <p className="mt-0.5 text-xs leading-relaxed text-muted">
                    {item.message}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => dismiss(item.id)}
                  aria-label="Đóng thông báo"
                  className="cursor-pointer rounded-full p-1 text-muted/70 transition-colors hover:bg-ocean-soft hover:text-ocean"
                >
                  ×
                </button>
              </div>
              <div className={`animate-toast-bar h-0.5 w-full ${accentBar}`} />
            </div>
          );
        })}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast(): ToastApi {
  return useContext(ToastContext);
}
