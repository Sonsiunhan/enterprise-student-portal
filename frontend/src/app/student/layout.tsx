import type { ReactNode } from "react";
import { AuthenticatedShell } from "@/components/layout/authenticated-shell";

const STUDENT_ROLES = ["STUDENT"] as const;

export default function StudentLayout({ children }: { children: ReactNode }) {
  return (
    <AuthenticatedShell allowedRoles={STUDENT_ROLES}>
      {children}
    </AuthenticatedShell>
  );
}
