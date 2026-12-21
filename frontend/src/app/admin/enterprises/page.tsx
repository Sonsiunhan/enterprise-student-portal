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
const labels = {
  PENDING_VERIFICATION: "Chờ xác minh",
  NEED_MORE_INFO: "Chờ bổ sung",
  VERIFIED: "Đã duyệt",
  REJECTED: "Từ chối",
};
type Enterprise = {
  userId: number;
  companyName: string;
  taxCode: string;
  email: string;
  representativeName: string;
  phone: string;
  website: string;
  description: string;
  verificationStatus: keyof typeof labels;
  verificationNote: string;
  proofFileId: number | null;
  proofFileName: string;
  createdAt: string;
};
const path = "/admin/enterprises";
export default function Page() {
  return (
    <Gate permission="ENTERPRISE_VERIFY">
      <Companies />
    </Gate>
  );
}
function Companies() {
  const [page, go] = useState(0),
    [params, search] = useState(""),
    [id, select] = useState<number>(),
    [ok, notice] = useState("");
  const { data, placeholder, reload } = useQuery<PageResponse<Enterprise>>(
    path + "?page=" + page + "&size=10&" + params
  );
  return (
    <div className="space-y-5">
      <PageHeader
        title="Xác minh doanh nghiệp"
        stats={
          data ? [{ label: "Hồ sơ", value: String(data.totalElements) }] : []
        }
      />
      <Card>
        <form
          className="flex flex-wrap items-end gap-4 p-5"
          onSubmit={(e) => {
            e.preventDefault();
            search(filters(e.currentTarget).toString());
            go(0);
            notice("");
          }}
        >
          <InputField
            label="Tìm doanh nghiệp"
            id="keyword"
            name="keyword"
            placeholder="Tên hoặc mã số thuế"
          />
          <SelectField label="Trạng thái" id="status" name="status">
            <option value="">Tất cả</option>
            {Object.entries(labels).map(([k, v]) => (
              <option key={k} value={k}>
                {v}
              </option>
            ))}
          </SelectField>
          <Button type="submit">Lọc hồ sơ</Button>
        </form>
        {ok && (
          <p role="status" className="bg-primary-soft p-3">
            {ok}
          </p>
        )}
        {!data ? (
          placeholder
        ) : !data.items.length ? (
          <EmptyState title="Không tìm thấy hồ sơ" />
        ) : (
          <>
            <Table
              heads={[
                "Doanh nghiệp",
                "Mã số thuế",
                "Ngày đăng ký",
                "Trạng thái",
                "Hồ sơ",
              ]}
            >
              {data.items.map((x) => (
                <tr key={x.userId}>
                  <td>
                    <strong>{x.companyName}</strong>
                    <div className="text-muted">{x.email}</div>
                  </td>
                  <td>{x.taxCode}</td>
                  <td>{date(x.createdAt)}</td>
                  <td>
                    <StatusBadge status={x.verificationStatus} />
                  </td>
                  <td>
                    <Button
                      size="sm"
                      variant="secondary"
                      onClick={() => {
                        notice("");
                        select(x.userId);
                      }}
                    >
                      Xem chi tiết
                    </Button>
                  </td>
                </tr>
              ))}
            </Table>
            <Pages page={page} total={data.totalPages} change={go} />
          </>
        )}
      </Card>
      {id !== undefined && (
        <Review
          id={id}
          close={() => select(undefined)}
          done={(s) => {
            notice(s);
            select(undefined);
            if (page && data?.items.length === 1) go(page - 1);
            else reload();
          }}
        />
      )}
    </div>
  );
}
function Review({
  id,
  close,
  done,
}: {
  id: number;
  close: () => void;
  done: (s: string) => void;
}) {
  const url = path + "/" + id;
  const { data: x, placeholder } = useQuery<Enterprise>(url);
  const { busy, run, feedback } = useAction();
  const [note, set] = useState("");
  function decide(decision: keyof typeof labels) {
    void run(async () => {
      if (decision !== "VERIFIED" && !note.trim())
        throw new Error("Vui lòng nhập lý do phản hồi.");
      await apiClient.patch(url + "/verify", { decision, note: note.trim() });
      done("Đã cập nhật hồ sơ · " + labels[decision]);
    });
  }
  return (
    <Modal title="Hồ sơ doanh nghiệp" close={close} busy={busy}>
      {!x ? (
        placeholder
      ) : (
        <>
          <StatusBadge status={x.verificationStatus} />
          <h3 className="font-bold text-ocean-dark">{x.companyName}</h3>
          <dl className="grid grid-cols-[auto_1fr] gap-3 text-sm">
            {Object.entries({
              "Mã số thuế": x.taxCode,
              "Đại diện": x.representativeName,
              Email: x.email,
              "Điện thoại": x.phone,
              "Trang web": x.website,
              "Giới thiệu": x.description,
              "Phản hồi": x.verificationNote,
            }).map(([k, v]) => (
              <div key={k} className="contents">
                <dt className="text-muted">{k}</dt>
                <dd className="break-all">{v || "—"}</dd>
              </div>
            ))}
          </dl>
          {x.proofFileId ? (
            <Button
              variant="outline"
              disabled={busy}
              onClick={() =>
                run(async () => {
                  const ticket = await apiClient.get<{ downloadUrl: string }>(
                    "/files/" + x.proofFileId + "/download-url"
                  );
                  const target = new URL(ticket.downloadUrl);
                  if (!["https:", "http:"].includes(target.protocol))
                    throw new Error("Đường dẫn tệp không hợp lệ.");
                  const link = document.createElement("a");
                  link.href = target.href;
                  link.target = "_blank";
                  link.rel = "noopener noreferrer";
                  link.click();
                })
              }
            >
              Xem minh chứng · {x.proofFileName}
            </Button>
          ) : (
            <p>Chưa có minh chứng</p>
          )}
          {feedback}
          {!["VERIFIED", "REJECTED"].includes(x.verificationStatus) && (
            <>
              <TextareaField
                id="note"
                label="Lý do phản hồi"
                maxLength={2000}
                value={note}
                onChange={(e) => set(e.target.value)}
              />
              <div className="flex flex-wrap gap-2">
                <Button disabled={busy} onClick={() => decide("VERIFIED")}>
                  Phê duyệt
                </Button>
                <Button
                  disabled={busy}
                  variant="ocean"
                  onClick={() => decide("NEED_MORE_INFO")}
                >
                  Yêu cầu bổ sung
                </Button>
                <Button
                  disabled={busy}
                  variant="danger"
                  onClick={() => decide("REJECTED")}
                >
                  Từ chối
                </Button>
              </div>
            </>
          )}
        </>
      )}
    </Modal>
  );
}
