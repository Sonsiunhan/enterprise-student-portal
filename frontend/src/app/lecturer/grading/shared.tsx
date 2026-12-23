import { useEffect, useState, type ReactNode } from "react";
import { apiClient } from "@/lib/api-client";
import { EmptyState } from "@/components/ui/empty-state";
import { Button } from "@/components/ui/button";
import { message } from "./model";

export function Load<T>({
  path,
  children,
}: {
  path: string;
  children: (data: T) => ReactNode;
}) {
  const [attempt, setAttempt] = useState(0);
  return (
    <Request
      key={path + "#" + attempt}
      path={path}
      retry={() => setAttempt((v) => v + 1)}
    >
      {children}
    </Request>
  );
}
function Request<T>({
  path,
  retry,
  children,
}: {
  path: string;
  retry: () => void;
  children: (data: T) => ReactNode;
}) {
  const [result, setResult] = useState<{ data: T } | { error: string }>();
  useEffect(() => {
    let active = true;
    apiClient.get<T>(path).then(
      (data) => {
        if (active) setResult({ data });
      },
      (err) => {
        if (active) setResult({ error: message(err) });
      }
    );
    return () => {
      active = false;
    };
  }, [path]);
  if (!result)
    return (
      <div
        role="status"
        aria-label="Đang tải"
        className="h-32 animate-pulse rounded-xl bg-ocean-soft"
      />
    );
  if ("error" in result)
    return (
      <EmptyState
        title={result.error}
        action={<Button onClick={retry}>Thử lại</Button>}
      />
    );
  return children(result.data);
}

export function Modal({
  title,
  children,
  close,
  busy,
}: {
  title: string;
  children: ReactNode;
  close: () => void;
  busy: boolean;
}) {
  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label={title}
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/45 p-4"
    >
      <section className="max-h-[90dvh] w-full max-w-xl space-y-4 overflow-auto rounded-2xl bg-surface p-6 text-sm shadow-lg wrap-anywhere">
        <div className="flex items-center justify-between gap-3">
          <h2 className="text-lg font-semibold text-ocean">{title}</h2>
          <Button size="sm" variant="outline" disabled={busy} onClick={close}>
            Đóng
          </Button>
        </div>
        {children}
      </section>
    </div>
  );
}
