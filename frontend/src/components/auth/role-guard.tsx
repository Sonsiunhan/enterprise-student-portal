"use client";

import { useEffect, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "@/contexts/auth-context";
import { ROLE_HOME_PATH } from "@/lib/role-routes";
import type { UserRole } from "@/types/api";

interface RoleGuardProps {
  allowedRoles: readonly UserRole[];
  children: ReactNode;
}

/**
 * Protects role-specific App Router segments, redirecting unauthenticated
 * users to /login and wrong-role users to their own home route.
 *
 * @author @Sonsiunhan
 */
export function RoleGuard({ allowedRoles, children }: RoleGuardProps) {
  const { user, isLoading } = useAuth();
  const router = useRouter();

  const isAuthorized = user !== null && allowedRoles.includes(user.role);

  useEffect(() => {
    if (isLoading) {
      return;
    }
    const targetPath = !user
      ? "/login"
      : !allowedRoles.includes(user.role)
        ? ROLE_HOME_PATH[user.role]
        : null;

    if (!targetPath) {
      return;
    }

    router.replace(targetPath);

    if (typeof window === "undefined") {
      return;
    }
    const fallbackTimer = window.setTimeout(() => {
      if (window.location.pathname !== targetPath) {
        window.location.assign(targetPath);
      }
    }, 600);
    return () => window.clearTimeout(fallbackTimer);
  }, [isLoading, user, allowedRoles, router]);

  if (isLoading) {
    return (
      <div
        role="status"
        aria-label="Đang kiểm tra phiên đăng nhập"
        className="mx-auto flex min-h-screen w-full max-w-6xl flex-col gap-5 px-4 py-8 sm:px-6"
      >
        <div className="h-14 w-full animate-pulse rounded-full bg-ocean-soft/70" />
        <div className="h-32 w-full animate-pulse rounded-3xl bg-ocean-soft/60" />
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <div className="h-44 animate-pulse rounded-2xl bg-ocean-soft/50" />
          <div className="h-44 animate-pulse rounded-2xl bg-ocean-soft/50" />
          <div className="h-44 animate-pulse rounded-2xl bg-ocean-soft/50" />
        </div>
      </div>
    );
  }

  if (!user) {
    return (
      <div
        role="status"
        aria-label="Đang chuyển về trang đăng nhập"
        className="flex min-h-screen flex-1 items-center justify-center px-6 py-16"
      >
        <div className="animate-fade-up w-full max-w-md rounded-3xl border border-border bg-surface p-8 text-center shadow-[0_18px_48px_rgba(19,73,121,0.10)]">
          <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-2xl bg-ocean-soft text-sm font-bold text-ocean">
            ES
          </div>
          <h1 className="text-lg font-bold text-ocean-dark">
            Phiên đăng nhập đã kết thúc
          </h1>
          <p className="mt-2 text-sm text-muted">
            Hệ thống đang tự động chuyển bạn về trang đăng nhập. Nếu trang chưa
            chuyển, hãy bấm nút bên dưới.
          </p>
          <a
            href="/login"
            className="mt-6 inline-flex h-10 items-center justify-center rounded-full bg-ocean px-6 text-sm font-semibold text-white shadow-xs transition-all hover:bg-ocean-dark"
          >
            Đăng nhập ngay
          </a>
        </div>
      </div>
    );
  }

  if (!isAuthorized) {
    const homePath = ROLE_HOME_PATH[user.role];
    return (
      <div
        role="status"
        aria-label="Đang chuyển về trang chính"
        className="flex min-h-screen flex-1 items-center justify-center px-6 py-16"
      >
        <div className="animate-fade-up w-full max-w-md rounded-3xl border border-border bg-surface p-8 text-center shadow-[0_18px_48px_rgba(19,73,121,0.10)]">
          <h1 className="text-lg font-bold text-ocean-dark">
            Đang chuyển về phân hệ của bạn
          </h1>
          <p className="mt-2 text-sm text-muted">
            Tài khoản hiện tại không có quyền truy cập khu vực này.
          </p>
          <a
            href={homePath}
            className="mt-6 inline-flex h-10 items-center justify-center rounded-full bg-ocean px-6 text-sm font-semibold text-white shadow-xs transition-all hover:bg-ocean-dark"
          >
            Về trang chính
          </a>
        </div>
      </div>
    );
  }

  return <>{children}</>;
}
