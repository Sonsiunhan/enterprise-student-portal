"use client";

import { useRef, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { RoleGuard } from "@/components/auth/role-guard";
import { DashboardShell } from "@/components/layout/dashboard-shell";
import { useAuth } from "@/contexts/auth-context";
import type { UserRole } from "@/types/api";

interface AuthenticatedShellProps {
  allowedRoles: readonly UserRole[];
  children: ReactNode;
}

function ShellBody({ children }: { children: ReactNode }) {
  const { user, logout } = useAuth();
  const router = useRouter();
  const loggingOutRef = useRef(false);

  if (!user) {
    return null;
  }

  const handleLogout = () => {
    if (loggingOutRef.current) {
      return;
    }
    loggingOutRef.current = true;
    void logout().finally(() => {
      router.replace("/login");
      if (typeof window !== "undefined") {
        window.setTimeout(() => {
          if (window.location.pathname !== "/login") {
            window.location.assign("/login");
          }
        }, 250);
      }
    });
  };

  return (
    <DashboardShell
      role={user.role}
      userName={user.fullName}
      onLogout={handleLogout}
    >
      {children}
    </DashboardShell>
  );
}

/**
 * Combines {@link RoleGuard} and {@link DashboardShell} for protected App
 * Router layout segments.
 *
 * @author @Sonsiunhan
 */
export function AuthenticatedShell({
  allowedRoles,
  children,
}: AuthenticatedShellProps) {
  return (
    <RoleGuard allowedRoles={allowedRoles}>
      <ShellBody>{children}</ShellBody>
    </RoleGuard>
  );
}
