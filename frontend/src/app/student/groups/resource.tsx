import { useEffect, useState, type ReactNode } from "react";
import { apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { message } from "./model";

export function Resource<T>({
  path,
  children,
}: {
  path: string;
  children: (data: T) => ReactNode;
}) {
  const [revision, setRevision] = useState(0);
  return (
    <Request
      key={path + "#" + revision}
      path={path}
      retry={() => setRevision((n) => n + 1)}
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
      (error) => {
        if (active) setResult({ error: message(error) });
      }
    );
    return () => {
      active = false;
    };
  }, [path]);
  if (!result)
    return (
      <div
        className="h-28 animate-pulse rounded-2xl bg-ocean-soft"
        role="status"
        aria-label="Đang tải"
      />
    );
  if ("error" in result)
    return (
      <div
        className="flex flex-wrap items-center gap-3 rounded-xl bg-surface p-4 text-sm text-red-700"
        role="alert"
      >
        Không tải được dữ liệu. {result.error}
        <Button variant="outline" size="sm" onClick={retry}>
          Thử lại
        </Button>
      </div>
    );
  return children(result.data);
}
