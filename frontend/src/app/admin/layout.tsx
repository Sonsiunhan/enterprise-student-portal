import type { ReactNode } from "react";
import { AuthenticatedShell } from "@/components/layout/authenticated-shell";

const ADMIN_ROLES = ["ADMIN"] as const;

export default function AdminLayout({ children }: { children: ReactNode }) {
  return (
    <AuthenticatedShell allowedRoles={ADMIN_ROLES}>
      {children}
    </AuthenticatedShell>
  );
}
