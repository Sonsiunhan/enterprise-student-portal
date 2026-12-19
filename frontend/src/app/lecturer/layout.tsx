import type { ReactNode } from "react";
import { AuthenticatedShell } from "@/components/layout/authenticated-shell";

const LECTURER_ROLES = ["LECTURER"] as const;

export default function LecturerLayout({ children }: { children: ReactNode }) {
  return (
    <AuthenticatedShell allowedRoles={LECTURER_ROLES}>
      {children}
    </AuthenticatedShell>
  );
}
