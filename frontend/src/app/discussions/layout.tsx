import type { ReactNode } from "react";
import { AuthenticatedShell } from "@/components/layout/authenticated-shell";

const ALL_ROLES = ["ADMIN", "ENTERPRISE", "LECTURER", "STUDENT"] as const;

export default function DiscussionsLayout({
  children,
}: {
  children: ReactNode;
}) {
  return (
    <AuthenticatedShell allowedRoles={ALL_ROLES}>{children}</AuthenticatedShell>
  );
}
