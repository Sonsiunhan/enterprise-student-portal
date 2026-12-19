"use client";

import type { ReactNode } from "react";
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

  if (!user) {
    return null;
  }

  const handleLogout = () => {
    void logout().finally(() => {
      router.replace("/login");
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
