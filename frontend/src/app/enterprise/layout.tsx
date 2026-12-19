import type { ReactNode } from "react";
import { AuthenticatedShell } from "@/components/layout/authenticated-shell";

const ENTERPRISE_ROLES = ["ENTERPRISE"] as const;

export default function EnterpriseLayout({
  children,
}: {
  children: ReactNode;
}) {
  return (
    <AuthenticatedShell allowedRoles={ENTERPRISE_ROLES}>
      {children}
    </AuthenticatedShell>
  );
}
