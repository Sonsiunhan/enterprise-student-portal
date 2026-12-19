"use client";

import { useState } from "react";
import {
  DashboardShell,
  type UserRoleKey,
} from "@/components/layout/dashboard-shell";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { EmptyState } from "@/components/ui/empty-state";
import {
  InputField,
  SelectField,
  TextareaField,
} from "@/components/ui/form-field";
import { PageHeader } from "@/components/ui/page-header";
import { ProgressBar } from "@/components/ui/progress-bar";
import { StatusBadge, type SystemStatus } from "@/components/ui/status-badge";

type ViewMode = "CARDS" | "TABLE" | "FORM" | "LOADING" | "EMPTY";

interface RequirementItem {
  id: string;
  title: string;
  category: string;
  categoryClass: string;
  milestones: number;
  groupsCount: number;
  progress: number;
  deadline: string;
  status: SystemStatus;
}

const INITIAL_ITEMS: RequirementItem[] = [
  {
    id: "1",
    title: "Hệ thống đối soát hóa đơn điện tử tự động bằng AI",
    category: "AI & Dữ liệu",
    categoryClass: "bg-primary-soft text-primary-soft-foreground",
    milestones: 4,
    groupsCount: 4,
    progress: 75,
    deadline: "25/12/2026",
    status: "PUBLISHED",
  },
  {
    id: "2",
    title: "Cổng theo dõi tiến độ thực tập sinh & đánh giá năng lực",
    category: "Ứng dụng Web",
    categoryClass: "bg-ocean-soft text-ocean",
    milestones: 3,
    groupsCount: 3,
    progress: 50,
    deadline: "10/01/2027",
    status: "IN_PROGRESS",
  },
  {
    id: "3",
    title: "Ứng dụng cảnh báo giao dịch bất thường ví điện tử",
    category: "Fintech",
    categoryClass: "bg-violet-100 text-violet-800",
    milestones: 4,
    groupsCount: 2,
    progress: 100,
    deadline: "15/12/2026",
    status: "APPROVED",
  },
  {
    id: "4",
    title: "Phân tích nhật ký truy cập thời gian thực trên Kafka",
    category: "Cloud & Hạ tầng",
    categoryClass: "bg-sky-100 text-sky-800",
    milestones: 3,
    groupsCount: 3,
    progress: 65,
    deadline: "18/12/2026",
    status: "NEEDS_REVISION",
  },
  {
    id: "5",
    title: "Đồng bộ danh mục sản phẩm đa sàn thương mại",
    category: "Ứng dụng Web",
    categoryClass: "bg-ocean-soft text-ocean",
    milestones: 2,
    groupsCount: 0,
    progress: 0,
    deadline: "30/12/2026",
    status: "DRAFT",
  },
  {
    id: "6",
    title: "Trợ lý gợi ý lộ trình học tập cá nhân hóa cho sinh viên",
    category: "AI & Dữ liệu",
    categoryClass: "bg-primary-soft text-primary-soft-foreground",
    milestones: 4,
    groupsCount: 5,
    progress: 85,
    deadline: "28/12/2026",
    status: "PUBLISHED",
  },
];

const FILTER_PILLS: { key: string; label: string }[] = [
  { key: "ALL", label: "Tất cả" },
  { key: "PUBLISHED", label: "Đang công khai" },
  { key: "IN_PROGRESS", label: "Đang thực hiện" },
  { key: "APPROVED", label: "Đạt nghiệm thu" },
  { key: "NEEDS_REVISION", label: "Cần chỉnh sửa" },
  { key: "DRAFT", label: "Bản nháp" },
];

export default function UiPreviewPage() {
  const [role, setRole] = useState<UserRoleKey>("ENTERPRISE");
  const [view, setView] = useState<ViewMode>("CARDS");
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<string>("ALL");
  const [deleteTarget, setDeleteTarget] = useState<RequirementItem | null>(
    null
  );
  const [titleInput, setTitleInput] = useState("");
  const [titleError, setTitleError] = useState<string | undefined>(undefined);
  const [isSaving, setIsSaving] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const [inspectorOpen, setInspectorOpen] = useState(false);

  const filtered = INITIAL_ITEMS.filter((item) => {
    const matchText = item.title.toLowerCase().includes(search.toLowerCase());
    const matchStatus = statusFilter === "ALL" || item.status === statusFilter;
    return matchText && matchStatus;
  });

  function notify(msg: string) {
    setToast(msg);
    setTimeout(() => setToast(null), 2600);
  }

  function handleSaveForm() {
    if (!titleInput.trim()) {
      setTitleError("Vui lòng nhập tên yêu cầu");
      return;
    }
    setTitleError(undefined);
    setIsSaving(true);
    setTimeout(() => {
      setIsSaving(false);
      setTitleInput("");
      setView("CARDS");
      notify("Đã tạo yêu cầu mới");
    }, 600);
  }

  return (
    <DashboardShell role={role} previewMode>
      {toast && (
        <div className="fixed top-20 right-6 z-50 flex items-center gap-2 rounded-full bg-ocean px-4 py-2 text-xs font-semibold text-white shadow-lg">
          <span className="h-2 w-2 rounded-full bg-primary" />
          {toast}
        </div>
      )}

      {view === "FORM" ? (
        <>
          <PageHeader
            title="Tạo yêu cầu mới"
            actions={
              <Button
                variant="outline"
                size="sm"
                className="border-white/25 bg-white/10 text-white hover:bg-white/20"
                onClick={() => {
                  setTitleError(undefined);
                  setView("CARDS");
                }}
              >
                ← Quay lại
              </Button>
            }
          />

          <Card className="mx-auto max-w-2xl">
            <CardContent className="space-y-4 p-6">
              <InputField
                id="req-title"
                label="Tên yêu cầu"
                required
                value={titleInput}
                onChange={(e) => {
                  setTitleInput(e.target.value);
                  if (titleError) setTitleError(undefined);
                }}
                placeholder="VD: Hệ thống quản lý kho thông minh"
                error={titleError}
              />

              <div className="grid gap-4 sm:grid-cols-2">
                <SelectField
                  id="req-category"
                  label="Lĩnh vực"
                  defaultValue="web"
                >
                  <option value="web">Ứng dụng Web</option>
                  <option value="ai">AI & Dữ liệu</option>
                  <option value="fintech">Fintech</option>
                  <option value="cloud">Cloud & Hạ tầng</option>
                </SelectField>

                <InputField
                  id="req-deadline"
                  label="Hạn hoàn thành"
                  type="date"
                  defaultValue="2026-12-30"
                />
              </div>

              <TextareaField
                id="req-summary"
                label="Nội dung bài toán"
                rows={4}
                placeholder="Nêu mục tiêu và sản phẩm bàn giao..."
              />

              <div className="flex justify-end gap-2.5 pt-2">
                <Button
                  variant="outline"
                  onClick={() => {
                    setTitleError(undefined);
                    setView("CARDS");
                  }}
                >
                  Hủy
                </Button>
                <Button
                  variant="primary"
                  loading={isSaving}
                  onClick={handleSaveForm}
                >
                  Tạo yêu cầu
                </Button>
              </div>
            </CardContent>
          </Card>
        </>
      ) : (
        <>
          {/* Khối 30% Ocean Hero nổi bật với nút 10% Aqua Green phát sáng */}
          <PageHeader
            title="Yêu cầu dự án"
            stats={[
              { value: "06", label: "Yêu cầu" },
              { value: "17", label: "Nhóm thực hiện" },
              { value: "03", label: "Chờ nghiệm thu" },
            ]}
            actions={
              <Button variant="primary" onClick={() => setView("FORM")}>
                + Tạo yêu cầu
              </Button>
            }
          />

          {/* Thanh lọc dạng Pill hiện đại + Tìm kiếm + Đổi Thẻ/Bảng */}
          {(view === "CARDS" || view === "TABLE") && (
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="flex flex-wrap items-center gap-1.5">
                {FILTER_PILLS.map((pill) => {
                  const active = statusFilter === pill.key;
                  return (
                    <button
                      key={pill.key}
                      type="button"
                      onClick={() => setStatusFilter(pill.key)}
                      className={`cursor-pointer rounded-full px-3.5 py-1.5 text-xs font-semibold transition-all ${
                        active
                          ? "bg-ocean text-white shadow-xs"
                          : "bg-surface/90 text-muted hover:bg-surface hover:text-ocean"
                      }`}
                    >
                      {pill.label}
                    </button>
                  );
                })}
              </div>

              <div className="flex items-center gap-2">
                <input
                  type="search"
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Tìm yêu cầu..."
                  className="h-9 w-52 rounded-full border border-border bg-surface px-4 text-sm text-foreground placeholder:text-muted/70 focus:border-ocean focus:ring-2 focus:ring-primary/30 focus:outline-none"
                />

                <div className="inline-flex rounded-full border border-border bg-surface p-0.5">
                  <button
                    type="button"
                    title="Xem dạng thẻ"
                    onClick={() => setView("CARDS")}
                    className={`cursor-pointer rounded-full px-3 py-1 text-xs font-semibold transition-colors ${
                      view === "CARDS"
                        ? "bg-ocean text-white"
                        : "text-muted hover:text-ocean"
                    }`}
                  >
                    Thẻ
                  </button>
                  <button
                    type="button"
                    title="Xem dạng bảng"
                    onClick={() => setView("TABLE")}
                    className={`cursor-pointer rounded-full px-3 py-1 text-xs font-semibold transition-colors ${
                      view === "TABLE"
                        ? "bg-ocean text-white"
                        : "text-muted hover:text-ocean"
                    }`}
                  >
                    Bảng
                  </button>
                </div>
              </div>
            </div>
          )}

          {/* CHẾ ĐỘ 1: LƯỚI THẺ MÀU SẮC HIỆN ĐẠI (CARDS) */}
          {view === "CARDS" &&
            (filtered.length === 0 ? (
              <EmptyState title="Không tìm thấy yêu cầu phù hợp" />
            ) : (
              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                {filtered.map((item) => (
                  <Card
                    key={item.id}
                    className="group flex flex-col justify-between transition-all duration-200 hover:-translate-y-0.5 hover:border-ocean/30 hover:shadow-[0_12px_28px_rgba(19,73,121,0.12)]"
                  >
                    <CardContent className="flex flex-1 flex-col justify-between space-y-4 p-5">
                      <div className="space-y-3">
                        <div className="flex items-center justify-between gap-2">
                          <span
                            className={`rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${item.categoryClass}`}
                          >
                            {item.category}
                          </span>
                          <StatusBadge status={item.status} />
                        </div>

                        <h2 className="line-clamp-2 text-base leading-snug font-bold text-ocean-dark group-hover:text-ocean">
                          {item.title}
                        </h2>
                      </div>

                      <div className="space-y-3 pt-1">
                        <ProgressBar value={item.progress} />

                        <div className="flex items-center justify-between border-t border-border/60 pt-3 text-xs text-muted">
                          <span>
                            {item.milestones} mốc · {item.groupsCount} nhóm ·{" "}
                            {item.deadline}
                          </span>

                          <div className="flex items-center gap-1">
                            <button
                              type="button"
                              onClick={() => notify(`Mở "${item.title}"`)}
                              className="cursor-pointer rounded-full px-2.5 py-1 font-semibold text-ocean transition-colors hover:bg-ocean-soft"
                            >
                              Mở
                            </button>
                            <button
                              type="button"
                              title="Xóa yêu cầu"
                              onClick={() => setDeleteTarget(item)}
                              className="cursor-pointer rounded-full px-2 py-1 font-medium text-rose-600 transition-colors hover:bg-rose-50"
                            >
                              Xóa
                            </button>
                          </div>
                        </div>
                      </div>
                    </CardContent>
                  </Card>
                ))}
              </div>
            ))}

          {/* CHẾ ĐỘ 2: BẢNG GỌN (DÙNG CHO CÁC MÀN QUẢN TRỊ NHƯ TÀI KHOẢN / LOG) */}
          {view === "TABLE" && (
            <Card className="overflow-hidden">
              {filtered.length === 0 ? (
                <div className="py-12 text-center text-sm text-muted">
                  Không tìm thấy yêu cầu phù hợp
                </div>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full border-collapse text-left text-sm">
                    <thead>
                      <tr className="border-b border-border bg-surface-muted text-xs font-semibold text-ocean">
                        <th className="px-5 py-3.5">Tên yêu cầu</th>
                        <th className="px-4 py-3.5">Lĩnh vực</th>
                        <th className="px-4 py-3.5">Tiến độ</th>
                        <th className="px-4 py-3.5">Hạn nộp</th>
                        <th className="px-4 py-3.5">Trạng thái</th>
                        <th className="px-5 py-3.5 text-right">Thao tác</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-border/70">
                      {filtered.map((item) => (
                        <tr
                          key={item.id}
                          className="transition-colors hover:bg-surface-muted/70"
                        >
                          <td className="px-5 py-3.5 font-semibold text-ocean-dark">
                            {item.title}
                          </td>
                          <td className="px-4 py-3.5">
                            <span
                              className={`rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${item.categoryClass}`}
                            >
                              {item.category}
                            </span>
                          </td>
                          <td className="w-40 px-4 py-3.5">
                            <ProgressBar value={item.progress} />
                          </td>
                          <td className="px-4 py-3.5 text-muted">
                            {item.deadline}
                          </td>
                          <td className="px-4 py-3.5">
                            <StatusBadge status={item.status} />
                          </td>
                          <td className="px-5 py-3.5 text-right">
                            <div className="inline-flex items-center gap-1">
                              <Button
                                size="sm"
                                variant="ghost"
                                onClick={() => notify(`Mở "${item.title}"`)}
                              >
                                Mở
                              </Button>
                              <Button
                                size="sm"
                                variant="ghost"
                                className="text-rose-600 hover:bg-rose-50 hover:text-rose-700"
                                onClick={() => setDeleteTarget(item)}
                              >
                                Xóa
                              </Button>
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </Card>
          )}

          {/* CHẾ ĐỘ 3: ĐANG TẢI */}
          {view === "LOADING" && (
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {[1, 2, 3].map((n) => (
                <Card key={n}>
                  <CardContent className="animate-pulse space-y-4 p-5">
                    <div className="flex justify-between">
                      <div className="h-5 w-20 rounded-full bg-ocean-soft" />
                      <div className="h-5 w-24 rounded-full bg-ocean-soft" />
                    </div>
                    <div className="h-5 w-4/5 rounded bg-ocean-soft" />
                    <div className="h-2 w-full rounded-full bg-ocean-soft" />
                  </CardContent>
                </Card>
              ))}
            </div>
          )}

          {/* CHẾ ĐỘ 4: DANH SÁCH RỖNG */}
          {view === "EMPTY" && (
            <EmptyState
              title="Chưa có yêu cầu dự án nào"
              action={
                <Button variant="primary" onClick={() => setView("FORM")}>
                  + Tạo yêu cầu
                </Button>
              }
            />
          )}
        </>
      )}

      <ConfirmDialog
        open={deleteTarget !== null}
        title="Xóa yêu cầu này?"
        description={
          deleteTarget ? `"${deleteTarget.title}" sẽ bị xóa vĩnh viễn.` : ""
        }
        confirmLabel="Xóa"
        cancelLabel="Hủy"
        variant="danger"
        onConfirm={() => {
          setDeleteTarget(null);
          notify("Đã xóa yêu cầu");
        }}
        onCancel={() => setDeleteTarget(null)}
      />

      {/* Nút nổi nhỏ góc dưới phải để chuyển thử 4 Vai trò & Trạng thái UX */}
      <div className="fixed right-4 bottom-4 z-40">
        {inspectorOpen ? (
          <div className="w-72 rounded-2xl border border-border bg-surface p-4 text-xs shadow-xl">
            <div className="flex items-center justify-between pb-2.5">
              <span className="font-bold text-ocean-dark">Xem thử mẫu UI</span>
              <button
                type="button"
                onClick={() => setInspectorOpen(false)}
                className="cursor-pointer text-muted hover:text-ocean"
              >
                Đóng ✕
              </button>
            </div>

            <div className="space-y-3 border-t border-border pt-2.5">
              <div>
                <p className="mb-1.5 text-[11px] font-semibold text-muted">
                  Menu theo vai trò
                </p>
                <div className="grid grid-cols-2 gap-1.5">
                  {(
                    [
                      ["ADMIN", "Quản trị viên (5)"],
                      ["ENTERPRISE", "Doanh nghiệp (3)"],
                      ["LECTURER", "Giảng viên (4)"],
                      ["STUDENT", "Sinh viên (5)"],
                    ] as const
                  ).map(([key, label]) => (
                    <button
                      key={key}
                      type="button"
                      onClick={() => setRole(key)}
                      className={`cursor-pointer rounded-lg px-2.5 py-1.5 text-left font-semibold ${
                        role === key
                          ? "bg-ocean text-white"
                          : "bg-surface-muted text-foreground"
                      }`}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <p className="mb-1.5 text-[11px] font-semibold text-muted">
                  Chế độ hiển thị
                </p>
                <div className="grid grid-cols-2 gap-1.5">
                  {(
                    [
                      ["CARDS", "Lưới thẻ (Cards)"],
                      ["TABLE", "Bảng gọn (Table)"],
                      ["FORM", "Biểu mẫu tạo"],
                      ["LOADING", "Đang tải"],
                      ["EMPTY", "Danh sách trống"],
                    ] as const
                  ).map(([key, label]) => (
                    <button
                      key={key}
                      type="button"
                      onClick={() => setView(key)}
                      className={`cursor-pointer rounded-lg px-2.5 py-1.5 text-left font-semibold ${
                        view === key
                          ? "bg-primary text-primary-foreground"
                          : "bg-surface-muted text-foreground"
                      }`}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </div>
        ) : (
          <button
            type="button"
            onClick={() => setInspectorOpen(true)}
            title="Đổi vai trò & trạng thái mẫu"
            className="cursor-pointer rounded-full bg-ocean px-4 py-2 text-xs font-semibold text-white shadow-lg transition-transform hover:scale-105"
          >
            ⚙ Đổi vai trò / trạng thái
          </button>
        )}
      </div>
    </DashboardShell>
  );
}
