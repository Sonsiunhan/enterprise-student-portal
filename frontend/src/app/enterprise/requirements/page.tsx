"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { ApiClientError } from "@/lib/api-client";
import { useToast } from "@/contexts/toast-context";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { EmptyState } from "@/components/ui/empty-state";
import { PageHeader } from "@/components/ui/page-header";
import { StatusBadge } from "@/components/ui/status-badge";
import {
  changeRequirementStatus,
  deleteEnterpriseRequirement,
  formatShortDate,
  listEnterpriseRequirements,
  type EnterpriseRequirement,
  type RequirementStatus,
} from "./requirements";

type StatusFilter = "" | RequirementStatus;

const STATUS_TABS: { value: StatusFilter; label: string }[] = [
  { value: "", label: "Tất cả" },
  { value: "DRAFT", label: "Bản nháp" },
  { value: "PUBLISHED", label: "Đang công khai" },
  { value: "CLOSED", label: "Đã đóng" },
];

type PendingAction =
  | { type: "publish"; item: EnterpriseRequirement }
  | { type: "close"; item: EnterpriseRequirement }
  | { type: "delete"; item: EnterpriseRequirement };

interface StatusCounts {
  all: number;
  DRAFT: number;
  PUBLISHED: number;
  CLOSED: number;
}

export default function EnterpriseRequirementsPage() {
  const toast = useToast();
  const [items, setItems] = useState<EnterpriseRequirement[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [counts, setCounts] = useState<StatusCounts | null>(null);
  const [page, setPage] = useState(0);
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("");
  const [keywordInput, setKeywordInput] = useState("");
  const [appliedKeyword, setAppliedKeyword] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [pendingAction, setPendingAction] = useState<PendingAction | null>(
    null
  );
  const [actionBusy, setActionBusy] = useState(false);

  useEffect(() => {
    let active = true;
    listEnterpriseRequirements({
      status: statusFilter,
      keyword: appliedKeyword,
      page,
      size: 12,
    })
      .then((res) => {
        if (!active) return;
        const list = res.items ?? [];
        setItems(list);
        setTotalElements(res.totalElements ?? 0);
        setTotalPages(res.totalPages ?? 0);
        if (!statusFilter && !appliedKeyword) {
          setCounts({
            all: res.totalElements ?? list.length,
            DRAFT: list.filter((i) => i.status === "DRAFT").length,
            PUBLISHED: list.filter((i) => i.status === "PUBLISHED").length,
            CLOSED: list.filter((i) => i.status === "CLOSED").length,
          });
        }
        setError("");
      })
      .catch((err) => {
        if (!active) return;
        setError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách yêu cầu dự án."
        );
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [statusFilter, appliedKeyword, page, reloadKey]);

  useEffect(() => {
    if (!statusFilter && !appliedKeyword) return;
    let active = true;
    listEnterpriseRequirements({
      status: "",
      keyword: "",
      page: 0,
      size: 100,
    })
      .then((res) => {
        if (!active) return;
        const allItems = res.items ?? [];
        setCounts({
          all: res.totalElements ?? allItems.length,
          DRAFT: allItems.filter((i) => i.status === "DRAFT").length,
          PUBLISHED: allItems.filter((i) => i.status === "PUBLISHED").length,
          CLOSED: allItems.filter((i) => i.status === "CLOSED").length,
        });
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [reloadKey, statusFilter, appliedKeyword]);

  async function handleConfirmAction() {
    if (!pendingAction || actionBusy) return;
    setActionBusy(true);
    setError("");
    try {
      if (pendingAction.type === "publish") {
        await changeRequirementStatus(pendingAction.item.id, "PUBLISHED");
        toast.success(`Đã công khai yêu cầu "${pendingAction.item.title}".`);
      } else if (pendingAction.type === "close") {
        await changeRequirementStatus(pendingAction.item.id, "CLOSED");
        toast.success(`Đã đóng yêu cầu "${pendingAction.item.title}".`);
      } else {
        await deleteEnterpriseRequirement(pendingAction.item.id);
        toast.success(`Đã xóa yêu cầu "${pendingAction.item.title}".`);
      }
      setPendingAction(null);
      setLoading(true);
      setReloadKey((k) => k + 1);
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Thao tác không thành công. Vui lòng thử lại."
      );
      setPendingAction(null);
    } finally {
      setActionBusy(false);
    }
  }

  const totalCount = counts?.all ?? totalElements;
  const publishedCount =
    counts?.PUBLISHED ?? items.filter((i) => i.status === "PUBLISHED").length;
  const draftCount =
    counts?.DRAFT ?? items.filter((i) => i.status === "DRAFT").length;

  return (
    <div className="space-y-6">
      <PageHeader
        title="Yêu cầu dự án"
        stats={[
          { label: "Tổng yêu cầu", value: String(totalCount) },
          { label: "Đang công khai", value: String(publishedCount) },
          { label: "Bản nháp", value: String(draftCount) },
        ]}
        actions={
          <Link
            href="/enterprise/requirements/new"
            className="inline-flex h-10 items-center justify-center rounded-full bg-primary px-5 text-sm font-semibold text-primary-foreground shadow-[0_6px_16px_rgba(47,211,160,0.32)] transition-all hover:bg-primary-hover"
          >
            + Tạo yêu cầu
          </Link>
        }
      />

      <div className="flex flex-wrap items-center justify-between gap-3">
        <div
          role="tablist"
          aria-label="Lọc theo trạng thái"
          className="flex flex-wrap items-center gap-2"
        >
          {STATUS_TABS.map((tab) => {
            const active = statusFilter === tab.value;
            const tabCount =
              tab.value === "" ? counts?.all : counts?.[tab.value];
            return (
              <button
                key={tab.value || "ALL"}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => {
                  setStatusFilter(tab.value);
                  setPage(0);
                }}
                className={`cursor-pointer rounded-full px-4 py-1.5 text-sm font-medium transition-all duration-200 ${
                  active
                    ? "bg-ocean text-white shadow-xs"
                    : "border border-border bg-surface text-ocean hover:bg-ocean-soft"
                }`}
              >
                {tab.label}
                {tabCount !== undefined ? ` (${tabCount})` : ""}
              </button>
            );
          })}
        </div>

        <form
          className="flex items-center gap-2"
          onSubmit={(e) => {
            e.preventDefault();
            setAppliedKeyword(keywordInput);
            setPage(0);
          }}
        >
          <input
            type="search"
            aria-label="Tìm kiếm yêu cầu"
            value={keywordInput}
            onChange={(e) => setKeywordInput(e.target.value)}
            placeholder="Tìm yêu cầu..."
            className="h-9 w-56 rounded-full border border-border bg-surface px-4 text-sm text-foreground placeholder:text-muted/70 focus:border-primary focus:ring-2 focus:ring-primary/15 focus:outline-none"
          />
          <Button type="submit" variant="ocean" className="h-9 px-4">
            Tìm
          </Button>
          {(appliedKeyword || statusFilter) && (
            <Button
              type="button"
              variant="outline"
              className="h-9 px-3.5"
              onClick={() => {
                setKeywordInput("");
                setAppliedKeyword("");
                setStatusFilter("");
                setPage(0);
              }}
            >
              Xóa lọc
            </Button>
          )}
        </form>
      </div>

      {error && (
        <p
          role="alert"
          className="rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700"
        >
          {error}
        </p>
      )}

      {loading ? (
        <div
          aria-label="Đang tải danh sách yêu cầu"
          className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
        >
          {[1, 2, 3].map((k) => (
            <div
              key={k}
              className="h-52 animate-pulse rounded-2xl border border-border bg-ocean-soft/70"
            />
          ))}
        </div>
      ) : items.length === 0 ? (
        <EmptyState
          title="Chưa có yêu cầu dự án nào phù hợp."
          action={
            <Link
              href="/enterprise/requirements/new"
              className="inline-flex h-10 items-center justify-center rounded-full bg-primary px-5 text-sm font-semibold text-primary-foreground hover:bg-primary-hover"
            >
              + Tạo yêu cầu mới
            </Link>
          }
        />
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {items.map((req) => {
            const cannotDelete = req.hasReceptions || req.receptionCount > 0;
            return (
              <Card key={req.id} className="flex flex-col justify-between">
                <CardContent className="flex flex-1 flex-col gap-3">
                  <div className="flex items-start justify-between gap-2">
                    {req.domainTag ? (
                      <span className="inline-flex rounded-full bg-primary-soft px-2.5 py-0.5 text-xs font-semibold text-ocean-dark">
                        {req.domainTag}
                      </span>
                    ) : (
                      <span className="inline-flex rounded-full bg-surface-muted px-2.5 py-0.5 text-xs font-medium text-muted">
                        Chung
                      </span>
                    )}
                    <StatusBadge status={req.status} />
                  </div>

                  <div>
                    <h2 className="line-clamp-2 text-base font-bold text-ocean-dark">
                      {req.title}
                    </h2>
                    {req.techStack && (
                      <p className="mt-1 line-clamp-1 text-xs font-medium text-muted">
                        {req.techStack}
                      </p>
                    )}
                  </div>

                  <div className="mt-auto grid grid-cols-2 gap-2 rounded-xl bg-surface-muted px-3 py-2 text-xs text-muted">
                    <div>
                      <span className="font-semibold text-ocean-dark">
                        {req.milestones?.length ?? 0}
                      </span>{" "}
                      mốc gốc
                    </div>
                    <div>
                      <span className="font-semibold text-ocean-dark">
                        {req.receptionCount}
                      </span>{" "}
                      giảng viên nhận
                    </div>
                    <div className="col-span-2">
                      Hạn đăng ký:{" "}
                      <span className="font-medium text-foreground">
                        {formatShortDate(req.registrationDeadline)}
                      </span>
                    </div>
                  </div>

                  <div className="flex flex-wrap items-center justify-end gap-2 border-t border-border/70 pt-3">
                    <Link
                      href={`/enterprise/requirements/${req.id}/edit`}
                      className="inline-flex h-8 items-center justify-center rounded-full border border-border px-3.5 text-xs font-semibold text-ocean transition-colors hover:bg-surface-muted"
                    >
                      Xem / Sửa
                    </Link>

                    {req.status === "DRAFT" && (
                      <Button
                        variant="primary"
                        className="h-8 px-3.5 text-xs"
                        onClick={() =>
                          setPendingAction({ type: "publish", item: req })
                        }
                      >
                        Công khai
                      </Button>
                    )}

                    {req.status === "PUBLISHED" && (
                      <Button
                        variant="secondary"
                        className="h-8 px-3.5 text-xs"
                        onClick={() =>
                          setPendingAction({ type: "close", item: req })
                        }
                      >
                        Đóng
                      </Button>
                    )}

                    <Button
                      variant="danger"
                      className="h-8 px-3.5 text-xs"
                      disabled={cannotDelete}
                      title={
                        cannotDelete
                          ? "Không thể xóa vì đã có giảng viên tiếp nhận"
                          : "Xóa yêu cầu"
                      }
                      onClick={() =>
                        setPendingAction({ type: "delete", item: req })
                      }
                    >
                      Xóa
                    </Button>
                  </div>
                </CardContent>
              </Card>
            );
          })}
        </div>
      )}

      {totalPages > 1 && (
        <div className="flex items-center justify-end gap-2">
          <Button
            variant="outline"
            className="h-9 px-4"
            disabled={page <= 0}
            onClick={() => setPage((p) => Math.max(0, p - 1))}
          >
            Trang trước
          </Button>
          <span className="text-sm text-muted">
            Trang {page + 1} / {totalPages}
          </span>
          <Button
            variant="outline"
            className="h-9 px-4"
            disabled={page + 1 >= totalPages}
            onClick={() => setPage((p) => p + 1)}
          >
            Trang sau
          </Button>
        </div>
      )}

      <ConfirmDialog
        open={pendingAction !== null}
        title={
          pendingAction?.type === "publish"
            ? "Công khai yêu cầu dự án"
            : pendingAction?.type === "close"
              ? "Đóng yêu cầu dự án"
              : "Xóa yêu cầu dự án"
        }
        description={
          pendingAction?.type === "publish"
            ? `Công khai "${pendingAction.item.title}" để Giảng viên tìm kiếm và tiếp nhận?`
            : pendingAction?.type === "close"
              ? `Đóng "${pendingAction.item.title}"? Giảng viên sẽ không thể tiếp nhận thêm yêu cầu này.`
              : `Xác nhận xóa vĩnh viễn "${pendingAction?.item.title ?? ""}"? Hành động này không thể hoàn tác.`
        }
        confirmLabel={
          pendingAction?.type === "publish"
            ? "Công khai"
            : pendingAction?.type === "close"
              ? "Đóng yêu cầu"
              : "Xóa"
        }
        variant={pendingAction?.type === "publish" ? "primary" : "danger"}
        loading={actionBusy}
        onConfirm={handleConfirmAction}
        onCancel={() => setPendingAction(null)}
      />
    </div>
  );
}
