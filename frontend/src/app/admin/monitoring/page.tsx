"use client";
import { useState } from "react";
import { apiClient } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState } from "@/components/ui/empty-state";
import {
  InputField,
  SelectField,
  TextareaField,
} from "@/components/ui/form-field";

import type { PageResponse } from "@/types/api";
import {
  useQuery,
  useAction,
  Modal,
  Table,
  Pages,
  filters,
  date,
} from "../_shared/controls";
import { useAuth } from "@/contexts/auth-context";
import { getAccessToken, clearAccessToken } from "@/lib/token-storage";
import { UNAUTHORIZED_EVENT } from "@/lib/api-client";
type Log = {
  id: number;
  timestamp: string;
  actorId: number | null;
  actorEmail: string;
  actorFullName: string;
  action: string;
  resourceType: string;
  resourceId: string;
  responseStatus: number;
  businessResult: string;
  details: string;
};
const statuses = {
  OPEN: "Mới ghi nhận",
  IN_PROGRESS: "Đang xử lý",
  RESOLVED: "Đã xử lý",
  CLOSED: "Đã đóng",
};
const levels = {
  LOW: "Thấp",
  MEDIUM: "Trung bình",
  HIGH: "Cao",
  CRITICAL: "Nghiêm trọng",
};
type Incident = {
  id: number;
  title: string;
  description: string;
  severity: keyof typeof levels;
  status: keyof typeof statuses;
  resolutionNote?: string;
  createdAt: string;
  auditLogId?: number;
};
const logs = "/admin/audit-logs",
  incidents = "/admin/incidents";
export default function Page() {
  const { hasPermission: can } = useAuth();
  const [tab, choose] = useState(can("AUDIT_VIEW") ? "logs" : "incidents");
  return (
    <div className="space-y-5">
      <PageHeader
        title="Giám sát hệ thống"
        actions={
          <div className="flex gap-2">
            {can("AUDIT_VIEW") && (
              <Button
                variant={tab === "logs" ? "primary" : "outline"}
                onClick={() => choose("logs")}
              >
                Nhật ký
              </Button>
            )}
            {can("INCIDENT_MANAGE") && (
              <Button
                variant={tab === "incidents" ? "primary" : "outline"}
                onClick={() => choose("incidents")}
              >
                Sự cố
              </Button>
            )}
          </div>
        }
      />
      {tab === "logs" && can("AUDIT_VIEW") ? (
        <Audit />
      ) : can("INCIDENT_MANAGE") ? (
        <Incidents />
      ) : (
        <EmptyState title="Bạn chưa có quyền giám sát" />
      )}
    </div>
  );
}
async function download(params: string, format: string) {
  const base = (
    process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080/api/v1"
  ).replace(/\/+$/, "");
  const token = getAccessToken();
  const res = await fetch(
    base + logs + "/export?format=" + format + "&" + params,
    { headers: token ? { Authorization: "Bearer " + token } : {} }
  );
  if (res.status === 401) {
    clearAccessToken();
    window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT));
  }
  if (!res.ok || res.headers.get("content-type")?.includes("json"))
    throw new Error(
      (await res.json().catch(() => null))?.message || "Không tải được báo cáo."
    );
  const url = URL.createObjectURL(await res.blob());
  const link = document.createElement("a");
  link.href = url;
  link.download =
    "nhat-ky-" +
    new Date().toISOString().slice(0, 10) +
    "." +
    format.toLowerCase();
  link.click();
  setTimeout(() => URL.revokeObjectURL(url), 30000);
}
function Audit() {
  const { hasPermission: can } = useAuth();
  const [params, search] = useState(""),
    [page, go] = useState(0),
    [format, setFormat] = useState("CSV"),
    [linked, link] = useState<number>(),
    [invalid, warn] = useState(false);
  const { data, placeholder } = useQuery<PageResponse<Log>>(
    logs + "?size=15&page=" + page + "&" + params
  );
  const { run, feedback, busy, clear, notice } = useAction();
  return (
    <Card>
      <form
        className="flex flex-wrap items-end gap-3 p-5"
        onSubmit={(e) => {
          e.preventDefault();
          clear();
          const q = filters(e.currentTarget);
          for (const k of ["from", "to"]) {
            const t = q.get(k);
            if (t)
              q.set(
                k,
                new Date(
                  t + (k === "to" ? "T23:59:59.999" : "T00:00:00")
                ).toISOString()
              );
          }
          const bad =
            !!q.get("to") && String(q.get("from") || "") > String(q.get("to"));
          warn(bad);
          if (!bad) {
            search(q.toString());
            go(0);
          }
        }}
      >
        <InputField id="from" label="Từ ngày" type="date" name="from" />
        <InputField type="date" id="to" label="Đến ngày" name="to" />
        <InputField
          label="Mã hành động"
          id="action"
          name="action"
          list="actions"
          placeholder="Nhập mã hành động"
        />
        <datalist id="actions">
          {[...new Set(data?.items.map((l) => l.action))].map((code) => (
            <option key={code} value={code} />
          ))}
        </datalist>
        <InputField
          label="Mã người thực hiện"
          type="number"
          min={1}
          name="actorId"
          id="actorId"
        />
        <Button type="submit">Lọc nhật ký</Button>
      </form>
      {invalid && (
        <p role="alert" className="px-5 text-red-700">
          Ngày kết thúc phải từ ngày bắt đầu trở đi.
        </p>
      )}
      {can("AUDIT_EXPORT") && (
        <div className="flex flex-wrap items-end justify-end gap-3 p-5 pt-0">
          <SelectField
            label="Định dạng"
            id="format"
            value={format}
            onChange={(e) => setFormat(e.target.value)}
          >
            <option>CSV</option>
            <option>XLSX</option>
          </SelectField>
          <Button
            loading={busy}
            disabled={invalid || !data?.items.length}
            variant="ocean"
            onClick={() =>
              run(
                () => download(params, format),
                "Đã tải báo cáo theo bộ lọc đang áp dụng."
              )
            }
          >
            Xuất báo cáo nhật ký
          </Button>
        </div>
      )}
      {feedback}
      {!data ? (
        placeholder
      ) : !data.items.length ? (
        <EmptyState title="Không có nhật ký phù hợp" />
      ) : (
        <>
          <Table
            heads={[
              "Thời gian",
              "Người thực hiện",
              "Hành động",
              "Đối tượng",
              "Kết quả",
              ...(can("INCIDENT_MANAGE") ? ["Sự cố"] : []),
            ]}
          >
            {data.items.map((l) => (
              <tr key={l.id}>
                <td>{date(l.timestamp)}</td>
                <td>
                  {l.actorFullName || l.actorEmail || "Hệ thống"}
                  {l.actorId && (
                    <div className="text-xs text-muted">Mã {l.actorId}</div>
                  )}
                </td>
                <td>
                  <details>
                    <summary className="cursor-pointer text-ocean">
                      {l.action}
                    </summary>
                    <p className="max-w-sm break-all">
                      {l.details || "Không có chi tiết"}
                    </p>
                  </details>
                </td>
                <td>
                  {l.resourceType} {l.resourceId}
                </td>
                <td>
                  {l.responseStatus} ·{" "}
                  {l.businessResult === "SUCCESS"
                    ? "Thành công"
                    : l.businessResult === "FAILURE" || l.responseStatus >= 400
                      ? "Thất bại"
                      : "Đã ghi nhận"}
                </td>
                {can("INCIDENT_MANAGE") && (
                  <td>
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => {
                        clear();
                        link(l.id);
                      }}
                    >
                      Ghi nhận
                    </Button>
                  </td>
                )}
              </tr>
            ))}
          </Table>
          <Pages page={page} total={data.totalPages} change={go} />
        </>
      )}
      {linked !== undefined && (
        <Editor
          logId={linked}
          close={() => link(undefined)}
          done={() => {
            link(undefined);
            notice("Đã ghi nhận sự cố.");
          }}
        />
      )}
    </Card>
  );
}
function Incidents() {
  const [page, go] = useState(0),
    [edit, select] = useState<Incident | null>(),
    [saved, notice] = useState(false);
  const { data, placeholder, reload } = useQuery<PageResponse<Incident>>(
    incidents + "?size=10&page=" + page
  );
  return (
    <Card>
      <div className="flex flex-wrap items-center justify-between gap-2 p-5">
        <strong>Sự cố hệ thống</strong>
        <Button
          onClick={() => {
            notice(false);
            select(null);
          }}
        >
          Ghi nhận sự cố
        </Button>
      </div>
      {saved && (
        <p role="status" className="p-4 text-ocean">
          Đã lưu sự cố.
        </p>
      )}
      {!data ? (
        placeholder
      ) : !data.items.length ? (
        <EmptyState title="Chưa có sự cố" />
      ) : (
        <>
          <Table heads={["Sự cố", "Ngày tạo", "Mức độ", "Trạng thái", "Xử lý"]}>
            {data.items.map((x) => (
              <tr key={x.id}>
                <td>{x.title}</td>
                <td>{date(x.createdAt)}</td>
                <td>{levels[x.severity]}</td>
                <td>{statuses[x.status]}</td>
                <td>
                  <Button
                    variant="secondary"
                    size="sm"
                    onClick={() => {
                      notice(false);
                      select(x);
                    }}
                  >
                    Cập nhật
                  </Button>
                </td>
              </tr>
            ))}
          </Table>
          <Pages page={page} total={data.totalPages} change={go} />
        </>
      )}
      {edit !== undefined && (
        <Editor
          item={edit ?? undefined}
          close={() => select(undefined)}
          done={() => {
            select(undefined);
            notice(true);
            reload();
          }}
        />
      )}
    </Card>
  );
}
function Editor({
  item,
  logId,
  done,
  close,
}: {
  item?: Incident;
  logId?: number;
  done: () => void;
  close: () => void;
}) {
  const { run, busy, feedback } = useAction();
  return (
    <Modal
      title={item ? "Cập nhật sự cố" : "Ghi nhận sự cố"}
      close={close}
      busy={busy}
    >
      <form
        className="grid gap-4"
        onSubmit={(e) => {
          e.preventDefault();
          const data = Object.fromEntries(new FormData(e.currentTarget));
          void run(async () => {
            if (item)
              await apiClient.patch(
                incidents + "/" + item.id + "/status",
                data
              );
            else {
              if (
                !String(data.title).trim() ||
                !String(data.description).trim()
              )
                throw new Error("Vui lòng nhập tiêu đề và mô tả.");
              await apiClient.post(incidents, { ...data, auditLogId: logId });
            }
            done();
          });
        }}
      >
        {item ? (
          <>
            <strong>{item.title}</strong>
            <p className="break-words text-sm">{item.description}</p>
            <SelectField
              id="status"
              name="status"
              label="Trạng thái"
              defaultValue={item.status}
            >
              {Object.entries(statuses).map(([k, v]) => (
                <option key={k} value={k}>
                  {v}
                </option>
              ))}
            </SelectField>
            <TextareaField
              id="resolutionNote"
              name="resolutionNote"
              label="Ghi chú xử lý"
              maxLength={2000}
              defaultValue={item.resolutionNote ?? ""}
            />
          </>
        ) : (
          <>
            <InputField
              required
              label="Tiêu đề"
              name="title"
              id="title"
              maxLength={255}
            />
            <TextareaField
              required
              label="Mô tả"
              id="description"
              name="description"
            />
            <SelectField label="Mức độ" name="severity" id="severity">
              {Object.entries(levels).map(([k, v]) => (
                <option key={k} value={k}>
                  {v}
                </option>
              ))}
            </SelectField>
          </>
        )}
        {feedback}
        <Button loading={busy} type="submit">
          Lưu sự cố
        </Button>
      </form>
    </Modal>
  );
}
