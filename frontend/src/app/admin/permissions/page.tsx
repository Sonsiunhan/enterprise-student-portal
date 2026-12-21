"use client";
import { useState } from "react";
import { apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState } from "@/components/ui/empty-state";
import { Gate, useQuery, Table, message } from "../_shared/controls";
import { ROLE_DISPLAY_LABEL } from "@/lib/role-routes";
import type { UserRole } from "@/types/api";
import { useAuth } from "@/contexts/auth-context";
type Permission = {
  id: number;
  code: string;
  name: string;
  description: string;
};
type Role = {
  id: number;
  code: UserRole;
  name: string;
  permissions: Permission[];
};
const essential = ["RBAC_MANAGE", "USER_MANAGE", "PROFILE_MANAGE"];
export default function Page() {
  return (
    <Gate permission="RBAC_MANAGE">
      <Permissions />
    </Gate>
  );
}
function Permissions() {
  const roles = useQuery<Role[]>("/admin/roles"),
    permissions = useQuery<Permission[]>("/admin/permissions");
  if (!roles.data) return roles.placeholder;
  if (!permissions.data) return permissions.placeholder;
  return !roles.data.length || !permissions.data.length ? (
    <EmptyState title="Chưa có cấu hình phân quyền" />
  ) : (
    <Matrix roles={roles.data} permissions={permissions.data} />
  );
}
function Matrix({
  roles,
  permissions,
}: {
  roles: Role[];
  permissions: Permission[];
}) {
  const { refreshUser } = useAuth();
  const [saved, setSaved] = useState(roles),
    [draft, change] = useState<Record<number, number[]>>({}),
    [busy, wait] = useState(false),
    [result, report] = useState("");
  function ids(r: Role) {
    return r.permissions.map((p) => p.id);
  }
  function toggle(r: Role, id: number) {
    const old = ids(r),
      set = new Set(draft[r.id] ?? old);
    if (set.has(id)) set.delete(id);
    else set.add(id);
    const next = { ...draft, [r.id]: Array.from(set) };
    if (set.size === old.length && old.every((v) => set.has(v)))
      delete next[r.id];
    change(next);
    report("");
  }
  const dirty = Object.keys(draft).length;
  async function save() {
    wait(true);
    report("");
    const failed: string[] = [],
      remaining = { ...draft },
      updated = [...saved];
    for (const [idx, role] of saved.entries()) {
      if (!draft[role.id]) continue;
      try {
        updated[idx] = await apiClient.put<Role>(
          "/admin/roles/" + role.id + "/permissions",
          { permissionIds: draft[role.id] }
        );
        delete remaining[role.id];
      } catch (e) {
        failed.push(ROLE_DISPLAY_LABEL[role.code] + " · " + message(e));
      }
    }
    setSaved(updated);
    change(remaining);
    report(
      failed.length
        ? "Chưa lưu được " + failed.join(" • ")
        : "Đã lưu cấu hình phân quyền."
    );
    if (
      saved.some((r) => r.code === "ADMIN" && draft[r.id] && !remaining[r.id])
    )
      await refreshUser();
    wait(false);
  }
  return (
    <div className="space-y-5">
      <PageHeader
        title="Phân quyền truy cập"
        stats={[
          { label: "Vai trò", value: String(saved.length) },
          { label: "Quyền", value: String(permissions.length) },
        ]}
      />
      <Card>
        <div className="flex flex-wrap items-center justify-between gap-3 p-5">
          <strong>
            {dirty ? dirty + " vai trò có thay đổi" : "Ma trận phân quyền"}
          </strong>
          <div className="flex flex-wrap gap-2">
            <Button
              disabled={!dirty || busy}
              variant="outline"
              onClick={() => {
                change({});
                report("");
              }}
            >
              Hủy thay đổi
            </Button>
            <Button disabled={!dirty} loading={busy} onClick={save}>
              Lưu cấu hình phân quyền
            </Button>
          </div>
        </div>
        {result && (
          <p role={dirty ? "alert" : "status"} className="px-5 pb-4 text-sm">
            {result}
          </p>
        )}
        <Table
          heads={[
            "Quyền",
            ...saved.map((r) => ROLE_DISPLAY_LABEL[r.code] || r.name),
          ]}
        >
          {permissions.map((p) => (
            <tr key={p.id}>
              <th
                scope="row"
                className="p-4 text-left font-medium"
                title={p.description}
              >
                {p.name}
              </th>
              {saved.map((r) => {
                const fixed = r.code === "ADMIN" && essential.includes(p.code);
                return (
                  <td key={r.id}>
                    <input
                      aria-label={p.name + " · " + ROLE_DISPLAY_LABEL[r.code]}
                      className="size-5 accent-ocean"
                      type="checkbox"
                      disabled={busy || fixed}
                      title={
                        fixed
                          ? "Quyền bắt buộc của quản trị viên"
                          : p.description
                      }
                      checked={(draft[r.id] ?? ids(r)).includes(p.id)}
                      onChange={() => toggle(r, p.id)}
                    />
                  </td>
                );
              })}
            </tr>
          ))}
        </Table>
      </Card>
    </div>
  );
}
