"use client";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState } from "@/components/ui/empty-state";
import { InputField } from "@/components/ui/form-field";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { StatusBadge } from "@/components/ui/status-badge";
import { useAuth } from "@/contexts/auth-context";
import { useToast } from "@/contexts/toast-context";
import { apiClient } from "@/lib/api-client";
import type { PageResponse } from "@/types/api";
import { RequirementDetail } from "./detail";
import {
  dateLabel,
  message,
  useRequirementData,
  type Summary,
  type Reception,
  type Detail,
} from "./requirements";

type View =
  | { kind: "public" | "received" }
  | { kind: "detail"; id: number; from: "public" | "received" };
const grid = "grid gap-4 sm:grid-cols-2 lg:grid-cols-3";

function readInitialOpenId(): number | null {
  if (typeof window === "undefined") return null;
  const raw = new URLSearchParams(window.location.search).get("open");
  const parsed = raw ? Number(raw) : NaN;
  return Number.isInteger(parsed) && parsed > 0 ? parsed : null;
}

export default function RequirementsPage() {
  const { hasPermission } = useAuth();
  const canSearch = hasPermission("REQUIREMENT_SEARCH");
  const canReceive = hasPermission("REQUIREMENT_RECEIVE");
  if (!canSearch && !canReceive)
    return (
      <EmptyState title="Bạn không có quyền truy cập ngân hàng yêu cầu." />
    );
  return (
    <Bank
      key={String(canSearch) + String(canReceive)}
      canSearch={canSearch}
      canReceive={canReceive}
    />
  );
}
type Permissions = { canSearch: boolean; canReceive: boolean };
function Bank({ canSearch, canReceive }: Permissions) {
  const toast = useToast();
  const [view, setView] = useState<View>(() => {
    const openId = canSearch ? readInitialOpenId() : null;
    if (openId) {
      return { kind: "detail", id: openId, from: "public" };
    }
    return { kind: canSearch ? "public" : "received" };
  });
  const [filters, setFilters] = useState("");
  const [page, setPage] = useState(0);
  const [revision, setRevision] = useState(0);
  function navigate(next: View, msg = "") {
    setView(next);
    if (msg) toast.success(msg);
  }
  function search(params: string) {
    setFilters(params);
    setPage(0);
    setRevision((v) => v + 1);
  }
  const path =
    view.kind === "detail"
      ? "/requirements/" + view.id
      : view.kind === "received"
        ? "/requirements/received"
        : "/requirements?" +
          new URLSearchParams({ page: String(page), size: "9" }) +
          (filters ? "&" + filters : "");
  return (
    <div className="space-y-5">
      <PageHeader title="Ngân hàng yêu cầu" />
      {view.kind !== "detail" && (
        <div className="inline-flex rounded-full bg-surface p-1 shadow-sm">
          {(["public", "received"] as const)
            .filter((kind) => (kind === "public" ? canSearch : canReceive))
            .map((kind) => (
              <Button
                key={kind}
                aria-pressed={view.kind === kind}
                variant={view.kind === kind ? "ocean" : "ghost"}
                onClick={() => navigate({ kind })}
              >
                {kind === "public" ? "Công khai" : "Đã tiếp nhận"}
              </Button>
            ))}
        </div>
      )}
      {canSearch && (
        <div hidden={view.kind !== "public"}>
          <Card className="p-4">
            <form
              id="search"
              className="grid items-end gap-3 sm:grid-cols-2 lg:grid-cols-3"
              onReset={() => search("")}
              onSubmit={(event) => {
                event.preventDefault();
                const query = new URLSearchParams();
                new FormData(event.currentTarget).forEach((value, key) => {
                  if (String(value).trim())
                    query.set(key, String(value).trim());
                });
                search(query.toString());
              }}
            >
              <InputField
                id="keyword"
                name="keyword"
                label="Từ khóa"
                placeholder="Tên, mục tiêu, công nghệ…"
              />
              <InputField id="domainTag" name="domainTag" label="Lĩnh vực" />
              <InputField
                id="enterpriseName"
                name="enterpriseName"
                label="Doanh nghiệp"
              />
              <InputField
                id="enterpriseId"
                name="enterpriseId"
                label="Mã doanh nghiệp"
                type="number"
                min={1}
                step={1}
              />
              <label className="flex items-center gap-2 py-2 text-sm">
                <input
                  type="checkbox"
                  name="openOnly"
                  value="true"
                  className="accent-ocean"
                />
                Chỉ hiện yêu cầu còn hạn
              </label>
              <div className="flex gap-2">
                <Button type="submit">Tìm kiếm</Button>
                <Button variant="ghost" type="reset">
                  Xóa bộ lọc
                </Button>
              </div>
            </form>
          </Card>
        </div>
      )}
      <Results
        canSearch={canSearch}
        canReceive={canReceive}
        key={path + "#" + revision}
        path={path}
        view={view}
        navigate={navigate}
        retry={() => setRevision((v) => v + 1)}
        changePage={(n) => {
          setPage(n);
        }}
      />
    </div>
  );
}

function Results({
  canSearch,
  canReceive,
  path,
  view,
  navigate,
  retry,
  changePage,
}: Permissions & {
  path: string;
  view: View;
  navigate: (next: View, msg?: string) => void;
  retry: () => void;
  changePage: (n: number) => void;
}) {
  const { data, error } = useRequirementData<
    PageResponse<Summary> | Reception[] | Detail
  >(path);
  const [target, setTarget] = useState<Reception>();
  const [saving, setSaving] = useState(false);
  async function cancel() {
    if (!canReceive || !target || target.assignedToClass || saving) return;
    setSaving(true);
    try {
      await apiClient.delete(
        "/requirements/" + target.requirementId + "/receive"
      );
      navigate({ kind: "received" }, "Đã hủy tiếp nhận yêu cầu.");
    } catch (err) {
      navigate({ kind: "received" }, message(err));
    }
    retry();
  }
  const back = () =>
    navigate({ kind: view.kind === "detail" ? view.from : "public" });
  if (error)
    return (
      <div role="alert">
        <EmptyState
          title={error}
          action={
            <div className="flex gap-2">
              <Button onClick={retry}>Thử lại</Button>
              {view.kind === "detail" && (
                <Button variant="outline" onClick={back}>
                  Quay lại danh sách
                </Button>
              )}
            </div>
          }
        />
      </div>
    );
  if (!data)
    return (
      <div role="status" aria-label="Đang tải" className={grid}>
        {[1, 2, 3].map((n) => (
          <div
            key={n}
            className="h-48 animate-pulse rounded-2xl bg-ocean-soft"
          />
        ))}
      </div>
    );
  if ("milestones" in data)
    return (
      <RequirementDetail
        item={data}
        canReceive={canReceive}
        onBack={back}
        onReceived={() =>
          navigate({ kind: "received" }, "Đã tiếp nhận yêu cầu thành công.")
        }
      />
    );
  const received = Array.isArray(data);
  const items = received ? data : data.items;
  return (
    <>
      {items.length === 0 ? (
        <EmptyState
          title={
            received ? "Chưa tiếp nhận yêu cầu nào" : "Không tìm thấy yêu cầu"
          }
          action={
            received ? (
              canSearch && <Button onClick={back}>Xem yêu cầu công khai</Button>
            ) : (
              <Button type="reset" form="search">
                Xem tất cả
              </Button>
            )
          }
        />
      ) : (
        <>
          <p className="text-sm font-semibold text-ocean">
            {received ? items.length : data.totalElements} yêu cầu
          </p>
          <div className={grid}>
            {items.map((item) => {
              const adopted = "requirementId" in item;
              const id = adopted ? item.requirementId : item.id;
              const openDetail = () => {
                if (canSearch) {
                  navigate({
                    kind: "detail",
                    id,
                    from: received ? "received" : "public",
                  });
                }
              };
              return (
                <Card
                  key={id}
                  role={canSearch ? "button" : undefined}
                  tabIndex={canSearch ? 0 : undefined}
                  onClick={openDetail}
                  onKeyDown={(e) => {
                    if (canSearch && (e.key === "Enter" || e.key === " ")) {
                      e.preventDefault();
                      openDetail();
                    }
                  }}
                  className={`flex min-w-0 flex-col gap-3 p-5 text-sm wrap-anywhere ${
                    canSearch ? "interactive-card" : ""
                  }`}
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="rounded-full bg-primary-soft px-3 py-1 text-xs font-semibold text-primary-soft-foreground">
                      {item.domainTag}
                    </span>
                    {adopted ? (
                      <StatusBadge status={item.requirementStatus} />
                    ) : item.receivedByCurrentLecturer ? (
                      <StatusBadge status="RECEIVED" />
                    ) : item.registrationOpen ? (
                      <StatusBadge status="PUBLISHED" />
                    ) : (
                      <StatusBadge status="OVERDUE" />
                    )}
                  </div>
                  <div>
                    <h2 className="text-lg font-bold text-ocean-dark">
                      {adopted ? item.requirementTitle : item.title}
                    </h2>
                    <p className="text-muted">{item.companyName}</p>
                  </div>
                  {adopted ? (
                    <>
                      <p>Tiếp nhận · {dateLabel(item.receivedAt)}</p>
                      <p className="whitespace-pre-wrap">{item.notes}</p>
                    </>
                  ) : (
                    <>
                      <p className="line-clamp-3">{item.objective}</p>
                      <p className="text-muted">{item.techStack}</p>
                      <p>
                        Hạn đăng ký · {dateLabel(item.registrationDeadline)}
                      </p>
                    </>
                  )}
                  {canReceive && adopted && (
                    <div
                      className="mt-auto flex flex-wrap items-center gap-2 border-t border-border pt-4"
                      onClick={(e) => e.stopPropagation()}
                    >
                      {item.assignedToClass ? (
                        <strong className="text-ocean">Đã giao cho lớp</strong>
                      ) : (
                        <Button
                          size="sm"
                          variant="danger"
                          onClick={(e) => {
                            e.stopPropagation();
                            setTarget(item);
                          }}
                        >
                          Hủy tiếp nhận
                        </Button>
                      )}
                    </div>
                  )}
                </Card>
              );
            })}
          </div>
        </>
      )}
      {!received && (data.page > 0 || data.hasNext) && (
        <nav
          aria-label="Phân trang"
          className="flex items-center justify-center gap-3 text-sm"
        >
          <Button
            variant="outline"
            disabled={!data.page}
            onClick={() => changePage(data.page - 1)}
          >
            Trang trước
          </Button>
          Trang {data.page + 1} / {data.totalPages}
          <Button
            variant="outline"
            disabled={!data.hasNext}
            onClick={() => changePage(data.page + 1)}
          >
            Trang sau
          </Button>
        </nav>
      )}
      <ConfirmDialog
        open={!!target}
        title="Hủy tiếp nhận yêu cầu?"
        description={target?.requirementTitle ?? ""}
        loading={saving}
        onConfirm={cancel}
        onCancel={() => setTarget(undefined)}
      />
    </>
  );
}
