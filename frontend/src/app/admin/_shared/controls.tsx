"use client";
import { useState, useEffect, useRef, type ReactNode } from "react";
import { apiClient, ApiClientError } from "@/lib/api-client";
import { useAuth } from "@/contexts/auth-context";
import { useToast } from "@/contexts/toast-context";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/ui/empty-state";
export function Gate({
  permission,
  children,
}: {
  permission: string;
  children: ReactNode;
}) {
  const { hasPermission } = useAuth();
  return hasPermission(permission) ? (
    children
  ) : (
    <EmptyState title="Bạn chưa có quyền truy cập chức năng này" />
  );
}
export function message(e: unknown) {
  return e instanceof ApiClientError
    ? e.fieldErrors[0]?.message || e.message
    : e instanceof Error
      ? e.message
      : "Không thể xử lý yêu cầu.";
}
export function useQuery<T>(path: string) {
  const [version, update] = useState(0),
    [result, set] = useState<{ key: string; data?: T; error?: string }>();
  const key = version + ":" + path;
  useEffect(() => {
    let live = true;
    apiClient.get<T>(path).then(
      (data) => {
        if (live) set({ key, data });
      },
      (err) => {
        if (live) set({ key, error: message(err) });
      }
    );
    return () => {
      live = false;
    };
  }, [key, path]);
  const current = result?.key === key ? result : undefined;
  function reload() {
    update((v) => v + 1);
  }
  return {
    data: current?.data,
    reload,
    placeholder: current?.error ? (
      <div role="alert" className="space-x-4 p-5 text-red-700">
        {current.error}
        <Button variant="outline" onClick={reload}>
          Thử lại
        </Button>
      </div>
    ) : (
      <p role="status" className="p-5 text-muted">
        Đang tải dữ liệu…
      </p>
    ),
  };
}
export function useAction() {
  const toast = useToast();
  const [busy, setBusy] = useState(false),
    [error, fail] = useState("");
  function clear() {
    fail("");
  }
  function notice(msg: string) {
    if (msg) toast.success(msg);
  }
  async function run(action: () => Promise<void>, success = "") {
    if (busy) return;
    clear();
    setBusy(true);
    try {
      await action();
      if (success) toast.success(success);
    } catch (e) {
      fail(message(e));
    } finally {
      setBusy(false);
    }
  }
  return {
    busy,
    run,
    clear,
    notice,
    feedback: error ? (
      <p className="rounded-xl bg-red-50 p-3 text-sm text-red-700" role="alert">
        {error}
      </p>
    ) : null,
  };
}
export function Modal({
  title,
  close,
  children,
  busy = false,
  wide = false,
}: {
  title: string;
  close: () => void;
  children: ReactNode;
  busy?: boolean;
  wide?: boolean;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const el = ref.current;
    el?.showModal();
    return () => el?.close();
  }, []);
  return (
    <dialog
      aria-label={title}
      ref={ref}
      onCancel={(e) => {
        e.preventDefault();
        if (!busy) close();
      }}
      className={`animate-pop-in m-auto max-h-[90dvh] ${wide ? "w-[min(94vw,48rem)]" : "w-[min(94vw,36rem)]"} space-y-4 overflow-y-auto rounded-2xl bg-surface p-6 text-foreground shadow-xl backdrop:bg-slate-900/45`}
    >
      <header className="flex items-center justify-between gap-3">
        <h2 className="text-lg font-bold">{title}</h2>
        <Button variant="ghost" disabled={busy} onClick={close}>
          Đóng
        </Button>
      </header>
      {children}
    </dialog>
  );
}
export function Table({
  heads,
  children,
}: {
  heads: string[];
  children: ReactNode;
}) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full text-left text-sm [&_td]:px-4 [&_td]:py-3 [&_tr]:border-b [&_tr]:border-border/60">
        <thead className="bg-surface-muted text-ocean-dark">
          <tr>
            {heads.map((h) => (
              <th scope="col" className="whitespace-nowrap px-4 py-3" key={h}>
                {h}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="[&_tr:hover]:bg-ocean-soft/40">{children}</tbody>
      </table>
    </div>
  );
}
export function Pages({
  page,
  total,
  change,
}: {
  page: number;
  total: number;
  change: (v: number) => void;
}) {
  return total <= 1 ? null : (
    <div className="flex items-center justify-end gap-3 p-4 text-sm">
      <Button
        size="sm"
        variant="outline"
        disabled={!page}
        onClick={() => change(page - 1)}
      >
        Trước
      </Button>
      Trang {page + 1} / {total}
      <Button
        size="sm"
        variant="outline"
        disabled={page + 1 >= total}
        onClick={() => change(page + 1)}
      >
        Sau
      </Button>
    </div>
  );
}
export function filters(form: HTMLFormElement) {
  const params = new URLSearchParams();
  new FormData(form).forEach((v, k) => {
    if (String(v).trim()) params.set(k, String(v).trim());
  });
  return params;
}
export function date(value: string) {
  return value ? new Date(value).toLocaleString("vi-VN") : "—";
}
