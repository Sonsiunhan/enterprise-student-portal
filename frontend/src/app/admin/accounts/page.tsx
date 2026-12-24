"use client";
import { useState } from "react";
import { apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState } from "@/components/ui/empty-state";
import { InputField, SelectField } from "@/components/ui/form-field";
import { StatusBadge } from "@/components/ui/status-badge";
import type { PageResponse } from "@/types/api";
import {
  Gate,
  useQuery,
  useAction,
  Modal,
  Table,
  Pages,
  filters,
  date,
} from "../_shared/controls";
import { ROLE_DISPLAY_LABEL } from "@/lib/role-routes";
import { useAuth } from "@/contexts/auth-context";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import type { AuthUser } from "@/types/api";
type Account = Omit<AuthUser, "permissions"> & { lastActivityAt: string };
const path = "/admin/accounts";
export default function Page() {
  return (
    <Gate permission="USER_MANAGE">
      <Accounts />
    </Gate>
  );
}
function Accounts() {
  const { user } = useAuth();
  const [page, go] = useState(0),
    [params, search] = useState(""),
    [edit, setEdit] = useState<Account>(),
    [target, select] = useState<Account>();
  const { data, placeholder, reload } = useQuery<PageResponse<Account>>(
    path + "?size=10&page=" + page + "&" + params
  );
  const totalSummary = useQuery<PageResponse<Account>>(path + "?size=1&page=0");
  const { feedback, run, busy, clear } = useAction();
  const locking = target?.status !== "LOCKED";
  function refresh() {
    totalSummary.reload();
    if (page && data?.items.length === 1) go(page - 1);
    else reload();
  }
  const totalAccounts =
    totalSummary.data?.totalElements ?? data?.totalElements ?? 0;
  return (
    <div className="space-y-5">
      <PageHeader
        title="Quản lý tài khoản"
        stats={
          data || totalSummary.data
            ? [
                { label: "Tổng tài khoản", value: String(totalAccounts) },
                ...(params && data
                  ? [
                      {
                        label: "Kết quả lọc",
                        value: String(data.totalElements),
                      },
                    ]
                  : []),
              ]
            : []
        }
      />
      <Card>
        <form
          className="flex flex-wrap items-end gap-4 p-5"
          onSubmit={(e) => {
            e.preventDefault();
            search(filters(e.currentTarget).toString());
            go(0);
            clear();
          }}
        >
          <InputField
            label="Tên hoặc email"
            name="keyword"
            id="keyword"
            placeholder="Tìm tài khoản"
          />
          <SelectField id="role" name="role" label="Vai trò">
            <option value="">Tất cả</option>
            {Object.entries(ROLE_DISPLAY_LABEL).map(([key, name]) => (
              <option value={key} key={key}>
                {name}
              </option>
            ))}
          </SelectField>
          <SelectField id="status" name="status" label="Trạng thái">
            <option value="">Tất cả</option>
            <option value="ACTIVE">Đang hoạt động</option>
            <option value="LOCKED">Đã khóa</option>
            <option value="PENDING_VERIFICATION">Chờ xác minh</option>
          </SelectField>
          <Button type="submit">Tìm kiếm</Button>
        </form>
        {!edit && feedback}
        {!data ? (
          placeholder
        ) : !data.items.length ? (
          <EmptyState title="Không tìm thấy tài khoản" />
        ) : (
          <>
            <Table
              heads={[
                "Tài khoản",
                "Vai trò",
                "Trạng thái",
                "Hoạt động gần nhất",
                "Thao tác",
              ]}
            >
              {data.items.map((x) => (
                <tr key={x.id}>
                  <td>
                    <strong>{x.fullName}</strong>
                    <div className="text-muted">{x.email}</div>
                  </td>
                  <td>{ROLE_DISPLAY_LABEL[x.role]}</td>
                  <td>
                    <StatusBadge status={x.status} />
                  </td>
                  <td>{date(x.lastActivityAt)}</td>
                  <td>
                    <div className="flex gap-2">
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => {
                          clear();
                          setEdit(x);
                        }}
                      >
                        Sửa
                      </Button>
                      {x.id !== user?.id &&
                        x.status !== "PENDING_VERIFICATION" && (
                          <Button
                            size="sm"
                            variant={
                              x.status === "LOCKED" ? "secondary" : "danger"
                            }
                            onClick={() => {
                              clear();
                              select(x);
                            }}
                          >
                            {x.status === "LOCKED" ? "Mở khóa" : "Khóa"}
                          </Button>
                        )}
                    </div>
                  </td>
                </tr>
              ))}
            </Table>
            <Pages page={page} total={data.totalPages} change={go} />
          </>
        )}
      </Card>
      {edit && (
        <Modal
          title="Sửa tài khoản"
          busy={busy}
          close={() => {
            clear();
            setEdit(undefined);
          }}
        >
          <p className="text-sm text-muted">{edit.email}</p>
          <form
            className="grid gap-4"
            onSubmit={(e) => {
              e.preventDefault();
              const input = Object.fromEntries(new FormData(e.currentTarget));
              void run(async () => {
                if (!String(input.fullName).trim())
                  throw new Error("Nhập họ và tên.");
                await apiClient.put(path + "/" + edit.id, input);
                setEdit(undefined);
                refresh();
              }, "Đã lưu tài khoản.");
            }}
          >
            <InputField
              label="Họ và tên"
              id="fullName"
              name="fullName"
              defaultValue={edit.fullName}
              maxLength={150}
              required
            />
            <InputField
              label="Số điện thoại"
              id="phone"
              name="phone"
              type="tel"
              maxLength={20}
              defaultValue={edit.phone ?? ""}
            />
            {feedback}
            <Button type="submit" loading={busy}>
              Lưu thay đổi
            </Button>
          </form>
        </Modal>
      )}
      {target && (
        <ConfirmDialog
          open
          title={locking ? "Khóa tài khoản?" : "Mở khóa tài khoản?"}
          description={target.fullName + " · " + target.email}
          confirmLabel={locking ? "Xác nhận khóa" : "Xác nhận mở khóa"}
          variant={locking ? "danger" : "primary"}
          loading={busy}
          onCancel={() => select(undefined)}
          onConfirm={() =>
            run(
              async () => {
                try {
                  await apiClient.patch(path + "/" + target.id + "/status", {
                    status: locking ? "LOCKED" : "ACTIVE",
                  });
                  refresh();
                } finally {
                  select(undefined);
                }
              },
              locking ? "Đã khóa tài khoản." : "Đã mở khóa tài khoản."
            )
          }
        />
      )}
    </div>
  );
}
