import { useEffect, useState, type ReactNode } from "react";
import { apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/ui/empty-state";
import { errorText } from "./model";

export function Resource<T>({
  path,
  children,
}: {
  path: string;
  children: (value: T) => ReactNode;
}) {
  const [attempt, setAttempt] = useState(0);
  return (
    <Request
      key={path + "#" + attempt}
      path={path}
      retry={() => setAttempt((n) => n + 1)}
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
  children: (value: T) => ReactNode;
}) {
  const [result, setResult] = useState<{ data: T } | { error: string }>();
  useEffect(() => {
    let active = true;
    apiClient.get<T>(path).then(
      (data) => {
        if (active) setResult({ data });
      },
      (e) => {
        if (active) setResult({ error: errorText(e) });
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
        className="h-36 animate-pulse rounded-2xl bg-ocean-soft"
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
