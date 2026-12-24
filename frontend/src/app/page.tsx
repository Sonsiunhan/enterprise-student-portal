"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "@/contexts/auth-context";
import { ROLE_HOME_PATH } from "@/lib/role-routes";

export default function Home() {
  const { user, isLoading } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (isLoading) {
      return;
    }
    const targetPath = user ? ROLE_HOME_PATH[user.role] : "/login";
    router.replace(targetPath);

    if (typeof window === "undefined") {
      return;
    }
    const timer = window.setTimeout(() => {
      if (window.location.pathname !== targetPath) {
        window.location.assign(targetPath);
      }
    }, 600);
    return () => window.clearTimeout(timer);
  }, [isLoading, user, router]);

  return (
    <div
      role="status"
      aria-label="Đang chuyển hướng"
      className="flex min-h-screen flex-1 flex-col items-center justify-center gap-4 px-6 py-16 text-foreground"
    >
      <div className="flex items-center gap-3 rounded-full border border-white/80 bg-surface px-6 py-3 text-sm font-medium text-ocean-dark shadow-[0_12px_32px_rgba(19,73,121,0.08)]">
        <span className="h-2.5 w-2.5 animate-pulse rounded-full bg-primary" />
        Đang tải Enterprise – Student Portal...
      </div>
      {!isLoading && !user && (
        <a
          href="/login"
          className="inline-flex h-9 items-center justify-center rounded-full bg-ocean px-5 text-xs font-semibold text-white shadow-xs transition-all hover:bg-ocean-dark"
        >
          Đăng nhập ngay
        </a>
      )}
    </div>
  );
}
