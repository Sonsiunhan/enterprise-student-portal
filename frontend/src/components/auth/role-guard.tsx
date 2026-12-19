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
    if (!user) {
      router.replace("/login");
      return;
    }
    if (!allowedRoles.includes(user.role)) {
      router.replace(ROLE_HOME_PATH[user.role]);
    }
  }, [isLoading, user, allowedRoles, router]);

  if (isLoading || !isAuthorized) {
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

  return <>{children}</>;
}
