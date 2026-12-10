import type { ReactNode } from "react";

export type UserRoleKey = "ADMIN" | "ENTERPRISE" | "LECTURER" | "STUDENT";

export interface NavItem {
  label: string;
  href: string;
  active?: boolean;
}

export const ROLE_META: Record<
  UserRoleKey,
  { label: string; userName: string; initials: string; nav: NavItem[] }
> = {
  ADMIN: {
    label: "Quản trị viên",
    userName: "Nguyễn Quản Trị",
    initials: "QT",
    nav: [
      { label: "Xác minh DN", href: "#enterprises", active: true },
      { label: "Tài khoản", href: "#accounts" },
      { label: "Phân quyền", href: "#permissions" },
      { label: "Nhật ký", href: "#monitoring" },
      { label: "Đồng bộ đào tạo", href: "#sync" },
    ],
  },
  ENTERPRISE: {
    label: "Doanh nghiệp",
    userName: "FPT Software",
    initials: "FP",
    nav: [
      { label: "Yêu cầu dự án", href: "#requirements", active: true },
      { label: "Nghiệm thu", href: "#acceptances" },
      { label: "Thảo luận", href: "#discussions" },
    ],
  },
  LECTURER: {
    label: "Giảng viên",
    userName: "TS. Đặng Đức Hạnh",
    initials: "ĐH",
    nav: [
      { label: "Ngân hàng yêu cầu", href: "#requirements", active: true },
      { label: "Bài tập lớp", href: "#assignments" },
      { label: "Chấm điểm", href: "#grading" },
      { label: "Thảo luận", href: "#discussions" },
    ],
  },
  STUDENT: {
    label: "Sinh viên",
    userName: "Lê Bá Sơn",
    initials: "BS",
    nav: [
      { label: "Bài tập", href: "#assignments", active: true },
      { label: "Nhóm của tôi", href: "#groups" },
      { label: "Nộp sản phẩm", href: "#submissions" },
      { label: "Kết quả", href: "#results" },
      { label: "Thảo luận", href: "#discussions" },
    ],
  },
};

export function DashboardShell({
  role,
  children,
}: {
  role: UserRoleKey;
  children: ReactNode;
}) {
  const meta = ROLE_META[role];

  return (
    <div className="flex min-h-screen flex-1 flex-col">
      {/* Thanh điều hướng nổi dạng Pill (Floating Top Pill Navigation) — tự co giãn đẹp cho cả 3 đến 5 mục */}
      <header className="sticky top-0 z-30 px-4 pt-4 pb-2 sm:px-6">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 rounded-full border border-white/80 bg-white/85 px-4 py-2 shadow-[0_8px_28px_rgba(19,73,121,0.08)] backdrop-blur-md">
          {/* Thương hiệu */}
          <a href="#home" className="flex items-center gap-2.5 pl-1">
            <span className="relative flex h-9 w-9 items-center justify-center rounded-full bg-ocean text-xs font-bold text-white shadow-xs">
              ES
              <span className="absolute -right-0.5 -bottom-0.5 h-3 w-3 rounded-full border-2 border-white bg-primary" />
            </span>
            <span className="text-sm font-bold tracking-tight text-ocean-dark">
              Enterprise<span className="text-ocean-light">Portal</span>
            </span>
          </a>

          {/* Cụm Menu chính căn giữa dạng Pill */}
          <nav className="flex flex-wrap items-center gap-1 rounded-full bg-background/80 p-1">
            {meta.nav.map((item) => (
              <a
                key={item.label}
                href={item.href}
                className={`flex items-center gap-1.5 rounded-full px-4 py-1.5 text-sm font-medium transition-all ${
                  item.active
                    ? "bg-ocean text-white shadow-xs"
                    : "text-foreground/80 hover:bg-white/70 hover:text-ocean"
                }`}
              >
                {item.active && (
                  <span className="h-1.5 w-1.5 rounded-full bg-primary" />
                )}
                {item.label}
              </a>
            ))}
          </nav>

          {/* Cụm Thông báo & Hồ sơ góc phải */}
          <div className="flex items-center gap-2 pr-1">
            <button
              type="button"
              title="Thông báo"
              aria-label="Thông báo"
              className="relative inline-flex h-9 w-9 cursor-pointer items-center justify-center rounded-full bg-background/80 text-ocean transition-colors hover:bg-ocean-soft"
            >
              <svg
                className="h-4 w-4"
                fill="none"
                viewBox="0 0 24 24"
                stroke="currentColor"
                strokeWidth={2}
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  d="M14.857 17.082a23.848 23.848 0 005.454-1.31A8.967 8.967 0 0118 9.75v-.7V9A6 6 0 006 9v.75a8.967 8.967 0 01-2.312 6.022c1.733.64 3.56 1.085 5.455 1.31m5.714 0a24.255 24.255 0 01-5.714 0m5.714 0a3 3 0 11-5.714 0"
                />
              </svg>
              <span className="absolute top-1.5 right-2 h-2 w-2 rounded-full bg-primary ring-2 ring-white" />
            </button>

            <a
              href="#profile"
              title={`${meta.userName} · ${meta.label} (Bấm để xem hồ sơ)`}
              className="flex items-center gap-2 rounded-full bg-background/80 py-1 pr-3 pl-1 transition-colors hover:bg-ocean-soft"
            >
              <span className="flex h-7 w-7 items-center justify-center rounded-full bg-ocean text-[11px] font-bold text-white">
                {meta.initials}
              </span>
              <span className="hidden text-xs font-semibold text-ocean-dark sm:inline">
                {meta.userName}
              </span>
            </a>
          </div>
        </div>
      </header>

      {/* Vùng nội dung chính mở rộng thoáng trên nền Ice Blue */}
      <main className="mx-auto w-full max-w-6xl flex-1 space-y-6 px-4 py-5 sm:px-6">
        {children}
      </main>
    </div>
  );
}
