"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useRef, useState, type ReactNode } from "react";
import {
  ROLE_DISPLAY_LABEL,
  ROLE_HOME_PATH,
  ROLE_NAV_ITEMS,
} from "@/lib/role-routes";
import type { UserRole } from "@/types/api";
import { NotificationBell } from "./notification-bell";

export type UserRoleKey = UserRole;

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

function computeInitials(name: string): string {
  const parts = name
    .trim()
    .split(/\s+/)
    .filter((part) => part.length > 0);
  if (parts.length === 0) {
    return "ES";
  }
  if (parts.length === 1) {
    return parts[0].slice(0, 2).toUpperCase();
  }
  return (
    parts[parts.length - 2][0] + parts[parts.length - 1][0]
  ).toUpperCase();
}

export interface DashboardShellProps {
  role: UserRoleKey;
  children: ReactNode;
  userName?: string;
  avatarUrl?: string | null;
  onLogout?: () => void;
  previewMode?: boolean;
}

/**
 * Shared Light-Mode shell featuring the Floating Top Pill Navigation bar with
 * an integrated Account Dropdown (Profile, Change Password, Logout).
 *
 * @author @Sonsiunhan
 */
export function DashboardShell({
  role,
  children,
  userName,
  avatarUrl,
  onLogout,
  previewMode = false,
}: DashboardShellProps) {
  const pathname = usePathname();
  const [menuOpen, setMenuOpen] = useState(false);
  const menuRef = useRef<HTMLDivElement | null>(null);
  const meta = ROLE_META[role];
  const displayName = userName?.trim() ? userName : meta.userName;
  const initials = userName?.trim() ? computeInitials(userName) : meta.initials;
  const roleLabel = ROLE_DISPLAY_LABEL[role];

  useEffect(() => {
    if (!menuOpen) return;
    const handleOutside = (event: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(event.target as Node)) {
        setMenuOpen(false);
      }
    };
    const handleEsc = (event: KeyboardEvent) => {
      if (event.key === "Escape") setMenuOpen(false);
    };
    document.addEventListener("mousedown", handleOutside);
    document.addEventListener("keydown", handleEsc);
    return () => {
      document.removeEventListener("mousedown", handleOutside);
      document.removeEventListener("keydown", handleEsc);
    };
  }, [menuOpen]);

  const navItems: NavItem[] = previewMode
    ? meta.nav
    : ROLE_NAV_ITEMS[role].map((item) => ({
        ...item,
        active:
          pathname === item.href ||
          (pathname?.startsWith(`${item.href}/`) ?? false),
      }));

  const homeHref = previewMode ? "#home" : ROLE_HOME_PATH[role];
  const profileHref = previewMode ? "#profile" : "/profile";
  const passwordHref = previewMode ? "#password" : "/profile?tab=password";

  return (
    <div className="flex min-h-screen flex-1 flex-col">
      {/* Thanh điều hướng nổi dạng Pill (Floating Top Pill Navigation) */}
      <header className="sticky top-0 z-30 px-4 pt-4 pb-2 sm:px-6">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 rounded-full border border-white/80 bg-white/85 px-4 py-2 shadow-[0_8px_28px_rgba(19,73,121,0.08)] backdrop-blur-md">
          {/* Thương hiệu */}
          {previewMode ? (
            <a href={homeHref} className="flex items-center gap-2.5 pl-1">
              <span className="relative flex h-9 w-9 items-center justify-center rounded-full bg-ocean text-xs font-bold text-white shadow-xs">
                ES
                <span className="absolute -right-0.5 -bottom-0.5 h-3 w-3 rounded-full border-2 border-white bg-primary" />
              </span>
              <span className="text-sm font-bold tracking-tight text-ocean-dark">
                Enterprise<span className="text-ocean-light">Portal</span>
              </span>
            </a>
          ) : (
            <Link href={homeHref} className="flex items-center gap-2.5 pl-1">
              <span className="relative flex h-9 w-9 items-center justify-center rounded-full bg-ocean text-xs font-bold text-white shadow-xs">
                ES
                <span className="absolute -right-0.5 -bottom-0.5 h-3 w-3 rounded-full border-2 border-white bg-primary" />
              </span>
              <span className="text-sm font-bold tracking-tight text-ocean-dark">
                Enterprise<span className="text-ocean-light">Portal</span>
              </span>
            </Link>
          )}

          {/* Cụm Menu chính căn giữa dạng Pill */}
          <nav className="flex flex-wrap items-center gap-1 rounded-full bg-background/80 p-1">
            {navItems.map((item) => {
              const classes = `flex items-center gap-1.5 rounded-full px-4 py-1.5 text-sm font-medium transition-all duration-200 ${
                item.active
                  ? "bg-ocean text-white shadow-xs"
                  : "text-foreground/80 hover:bg-white/80 hover:text-ocean"
              }`;

              const content = (
                <>
                  {item.active && (
                    <span className="h-1.5 w-1.5 rounded-full bg-primary" />
                  )}
                  {item.label}
                </>
              );

              return previewMode ? (
                <a key={item.label} href={item.href} className={classes}>
                  {content}
                </a>
              ) : (
                <Link key={item.href} href={item.href} className={classes}>
                  {content}
                </Link>
              );
            })}
          </nav>

          {/* Cụm Thông báo & Tài khoản góc phải */}
          <div className="flex items-center gap-2 pr-1">
            <NotificationBell role={role} previewMode={previewMode} />

            <div ref={menuRef} className="relative">
              <button
                type="button"
                onClick={() => setMenuOpen((prev) => !prev)}
                aria-expanded={menuOpen}
                aria-haspopup="menu"
                aria-label="Menu tài khoản"
                title={`${displayName} · ${roleLabel}`}
                className="flex cursor-pointer items-center gap-2 rounded-full bg-background/80 py-1 pr-3 pl-1 transition-all duration-200 hover:bg-ocean-soft"
              >
                {avatarUrl ? (
                  // eslint-disable-next-line @next/next/no-img-element
                  <img
                    src={avatarUrl}
                    alt={displayName}
                    className="h-7 w-7 rounded-full object-cover ring-1 ring-white"
                  />
                ) : (
                  <span className="flex h-7 w-7 items-center justify-center rounded-full bg-ocean text-[11px] font-bold text-white shadow-xs">
                    {initials}
                  </span>
                )}
                <span className="hidden text-xs font-semibold text-ocean-dark sm:inline">
                  {displayName}
                </span>
                <svg
                  className={`hidden h-3.5 w-3.5 text-muted transition-transform duration-200 sm:inline ${
                    menuOpen ? "rotate-180" : ""
                  }`}
                  fill="none"
                  viewBox="0 0 24 24"
                  stroke="currentColor"
                  strokeWidth={2.2}
                >
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    d="M19.5 8.25l-7.5 7.5-7.5-7.5"
                  />
                </svg>
              </button>

              {menuOpen && (
                <div
                  role="menu"
                  aria-label="Tùy chọn tài khoản"
                  className="animate-pop-in absolute right-0 z-50 mt-2.5 w-56 overflow-hidden rounded-2xl border border-border bg-surface p-1.5 shadow-[0_18px_48px_rgba(19,73,121,0.16)]"
                >
                  <div className="border-b border-border/70 px-3 py-2.5">
                    <p className="truncate text-xs font-bold text-ocean-dark">
                      {displayName}
                    </p>
                    <p className="mt-0.5 text-[11px] text-muted">{roleLabel}</p>
                  </div>

                  <div className="py-1">
                    {previewMode ? (
                      <>
                        <a
                          role="menuitem"
                          href={profileHref}
                          onClick={() => setMenuOpen(false)}
                          className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-ocean-soft/70 hover:text-ocean"
                        >
                          Hồ sơ cá nhân
                        </a>
                        <a
                          role="menuitem"
                          href={passwordHref}
                          onClick={() => setMenuOpen(false)}
                          className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-ocean-soft/70 hover:text-ocean"
                        >
                          Đổi mật khẩu
                        </a>
                      </>
                    ) : (
                      <>
                        <Link
                          role="menuitem"
                          href={profileHref}
                          onClick={() => setMenuOpen(false)}
                          className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-ocean-soft/70 hover:text-ocean"
                        >
                          Hồ sơ cá nhân
                        </Link>
                        <Link
                          role="menuitem"
                          href={passwordHref}
                          onClick={() => setMenuOpen(false)}
                          className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-ocean-soft/70 hover:text-ocean"
                        >
                          Đổi mật khẩu
                        </Link>
                      </>
                    )}
                  </div>

                  {onLogout && (
                    <div className="border-t border-border/70 pt-1">
                      <button
                        type="button"
                        role="menuitem"
                        onClick={() => {
                          setMenuOpen(false);
                          onLogout();
                        }}
                        className="flex w-full cursor-pointer items-center gap-2.5 rounded-xl px-3 py-2 text-left text-xs font-semibold text-red-600 transition-colors hover:bg-red-50"
                      >
                        Đăng xuất
                      </button>
                    </div>
                  )}
                </div>
              )}
            </div>
          </div>
        </div>
      </header>

      {/* Vùng nội dung chính căn giữa rộng thoáng */}
      <main className="animate-fade-up mx-auto flex w-full max-w-6xl flex-1 flex-col gap-6 px-4 pt-4 pb-12 sm:px-6">
        {children}
      </main>
    </div>
  );
}
