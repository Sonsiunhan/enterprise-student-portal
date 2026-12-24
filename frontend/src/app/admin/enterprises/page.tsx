"use client";
import { useState } from "react";
import { apiClient } from "@/lib/api-client";
import { useToast } from "@/contexts/toast-context";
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

type PresignedTicket = {
  downloadUrl: string;
  contentType?: string;
  originalFilename?: string;
};

const path = "/admin/enterprises";

function readInitialOpenId(): number | undefined {
  if (typeof window === "undefined") return undefined;
  const raw = new URLSearchParams(window.location.search).get("open");
  const parsed = raw ? Number(raw) : NaN;
  return Number.isInteger(parsed) && parsed > 0 ? parsed : undefined;
}

function isImageProof(filename?: string, contentType?: string): boolean {
  if (contentType?.startsWith("image/")) return true;
  return /\.(png|jpe?g|webp|gif)$/i.test(filename ?? "");
}

function isPdfProof(filename?: string, contentType?: string): boolean {
  if (contentType === "application/pdf") return true;
  return /\.pdf$/i.test(filename ?? "");
}

export default function Page() {
  return (
    <Gate permission="ENTERPRISE_VERIFY">
      <Companies />
    </Gate>
  );
}

function Companies() {
  const toast = useToast();
  const [page, go] = useState(0),
    [params, search] = useState(""),
    [id, select] = useState<number | undefined>(() => readInitialOpenId());
  const { data, placeholder, reload } = useQuery<PageResponse<Enterprise>>(
    path + "?page=" + page + "&size=10&" + params
  );
  const totalSummary = useQuery<PageResponse<Enterprise>>(
    path + "?page=0&size=1"
  );
  const totalCount =
    totalSummary.data?.totalElements ?? data?.totalElements ?? 0;

  return (
    <div className="space-y-5">
      <PageHeader
        title="Xác minh doanh nghiệp"
        stats={
          data || totalSummary.data
            ? [
                { label: "Tổng hồ sơ", value: String(totalCount) },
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
                <tr
                  key={x.userId}
                  onClick={() => select(x.userId)}
                  className="cursor-pointer transition-colors hover:bg-ocean-soft/35"
                >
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
                      variant="outline"
                      onClick={(e) => {
                        e.stopPropagation();
                        select(x.userId);
                      }}
                    >
                      Xem chi tiết
                    </Button>
                  </td>
                </tr>
              ))}
            </Table>
            <Pages page={data.page} total={data.totalPages} change={go} />
          </>
        )}
      </Card>
      {id && (
        <Review
          key={id}
          id={id}
          close={() => select(undefined)}
          done={(msg) => {
            select(undefined);
            toast.success(msg);
            totalSummary.reload();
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
  done: (msg: string) => void;
}) {
  const url = path + "/" + id;
  const { data: x, placeholder } = useQuery<Enterprise>(url);
  const { busy, run, feedback } = useAction();
  const [note, set] = useState("");
  const [preview, setPreview] = useState<{
    url: string;
    contentType?: string;
  } | null>(null);
  const [previewOpen, setPreviewOpen] = useState(false);
  const [loadingPreview, setLoadingPreview] = useState(false);
  const [previewError, setPreviewError] = useState("");

  async function loadInlinePreview(proofFileId: number) {
    if (preview) {
      setPreviewOpen((v) => !v);
      return;
    }
    setLoadingPreview(true);
    setPreviewError("");
    try {
      const ticket = await apiClient.get<PresignedTicket>(
        `/files/${proofFileId}/download-url?inline=true`
      );
      const target = new URL(ticket.downloadUrl);
      if (!["https:", "http:"].includes(target.protocol)) {
        throw new Error("Đường dẫn tệp không hợp lệ.");
      }
      setPreview({ url: target.href, contentType: ticket.contentType });
      setPreviewOpen(true);
    } catch {
      setPreviewError("Không thể tải xem trước tệp minh chứng.");
    } finally {
      setLoadingPreview(false);
    }
  }

  function decide(decision: keyof typeof labels) {
    void run(async () => {
      if (decision !== "VERIFIED" && !note.trim())
        throw new Error("Vui lòng nhập lý do phản hồi.");
      await apiClient.patch(url + "/verify", { decision, note: note.trim() });
      done("Đã cập nhật hồ sơ · " + labels[decision]);
    });
  }

  const showImage =
    preview && isImageProof(x?.proofFileName, preview.contentType);
  const showPdf = preview && isPdfProof(x?.proofFileName, preview.contentType);

  return (
    <Modal title="Hồ sơ doanh nghiệp" close={close} busy={busy} wide>
      {!x ? (
        placeholder
      ) : (
        <>
          <div className="flex flex-wrap items-center gap-3">
            <StatusBadge status={x.verificationStatus} />
            <h3 className="text-base font-bold text-ocean-dark">
              {x.companyName}
            </h3>
          </div>
          <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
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
            <div className="space-y-3 rounded-2xl border border-border bg-surface-muted/60 p-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="min-w-0">
                  <p className="text-xs font-semibold text-muted">
                    Tệp minh chứng pháp lý
                  </p>
                  <p className="truncate text-sm font-semibold text-ocean-dark">
                    {x.proofFileName}
                  </p>
                </div>
                <div className="flex flex-wrap gap-2">
                  <Button
                    size="sm"
                    variant="ocean"
                    disabled={busy || loadingPreview}
                    loading={loadingPreview}
                    onClick={() => void loadInlinePreview(x.proofFileId!)}
                  >
                    {previewOpen ? "Ẩn xem trước" : "Xem trước trực tiếp"}
                  </Button>
                  <Button
                    size="sm"
                    variant="outline"
                    disabled={busy}
                    onClick={() =>
                      run(async () => {
                        const ticket = await apiClient.get<PresignedTicket>(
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
                    Tải xuống
                  </Button>
                </div>
              </div>

              {previewError && (
                <p role="alert" className="text-xs text-red-700">
                  {previewError}
                </p>
              )}

              {previewOpen && preview && (
                <div className="animate-fade-up overflow-hidden rounded-xl border border-border bg-white">
                  {showImage ? (
                    // eslint-disable-next-line @next/next/no-img-element
                    <img
                      src={preview.url}
                      alt={`Minh chứng ${x.proofFileName}`}
                      className="max-h-[420px] w-full bg-surface-muted object-contain"
                    />
                  ) : showPdf ? (
                    <iframe
                      src={preview.url}
                      title={`Xem trước ${x.proofFileName}`}
                      className="h-[420px] w-full border-0"
                    />
                  ) : (
                    <div className="p-4 text-center text-xs text-muted">
                      Trình duyệt không hỗ trợ xem trước trực tiếp định dạng
                      này.{" "}
                      <a
                        href={preview.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="font-semibold text-ocean underline"
                      >
                        Mở ở tab mới
                      </a>
                    </div>
                  )}
                </div>
              )}
            </div>
          ) : (
            <p className="text-sm text-muted">Chưa có minh chứng</p>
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
