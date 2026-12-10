import type { ReactNode } from "react";

export function EmptyState({
  title,
  action,
}: {
  title: string;
  action?: ReactNode;
}) {
  return (
    <div className="flex flex-col items-center justify-center rounded-xl border border-border bg-surface px-6 py-16 text-center">
      <p className="text-sm font-medium text-muted">{title}</p>
      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}
