"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { apiClient, ApiClientError } from "@/lib/api-client";
import { getAccessToken } from "@/lib/token-storage";
import type { PageResponse, UserRole } from "@/types/api";

export interface NotificationItem {
  id: number;
  eventId: string;
  eventType: string;
  channel: "IN_APP" | "EMAIL" | "BOTH";
  title: string;
  content: string;
  referenceType: string | null;
  referenceId: number | null;
  status: string;
  read: boolean;
  readAt: string | null;
  sentAt: string | null;
  createdAt: string;
}

interface UnreadCountResponse {
  unreadCount: number;
}

interface NotificationBellProps {
  role: UserRole;
  previewMode?: boolean;
}

const POLL_INTERVAL_MS = 15_000;

function resolveNotificationRoute(
  item: Pick<NotificationItem, "eventType" | "referenceType" | "referenceId">,
  role: UserRole
): string | null {
  const ref = item.referenceId;
  const openParam = ref ? `?open=${ref}` : "";
  const highlightParam = ref ? `?highlight=${ref}` : "";

  switch (item.eventType) {
    case "ENTERPRISE_REGISTERED":
      return role === "ADMIN" ? `/admin/enterprises${openParam}` : null;
    case "ENTERPRISE_VERIFICATION_DECIDED":
      return role === "ENTERPRISE" ? "/enterprise/requirements" : null;
    case "REQUIREMENT_SUBMITTED":
    case "REQUIREMENT_REVIEWED":
      return role === "LECTURER"
        ? `/lecturer/requirements${openParam}`
        : role === "ENTERPRISE"
          ? "/enterprise/requirements"
          : null;
    case "TASK_ASSIGNED":
      return role === "STUDENT"
        ? `/student/assignments${highlightParam}`
        : null;
    case "GROUP_INVITATION_SENT":
    case "GROUP_INVITATION_RESPONDED":
      return role === "STUDENT" ? `/student/groups${highlightParam}` : null;
    case "SUBMISSION_UPLOADED":
      return role === "LECTURER"
        ? `/lecturer/grading${highlightParam}`
        : role === "ENTERPRISE"
          ? `/enterprise/acceptances${highlightParam}`
          : role === "STUDENT"
            ? "/student/submissions"
            : null;
    case "DEADLINE_EXTENDED":
      return role === "STUDENT" ? "/student/submissions" : null;
    case "ACCEPTANCE_RECORDED":
    case "GRADE_PUBLISHED":
      return role === "STUDENT" ? "/student/results" : null;
    default:
      return null;
  }
}

function formatNotificationTime(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) {
    return "";
  }
  const diffMs = Date.now() - date.getTime();
  if (diffMs >= 0 && diffMs < 60_000) {
    return "Vừa xong";
  }
  if (diffMs >= 0 && diffMs < 3_600_000) {
    return `${Math.floor(diffMs / 60_000)} phút trước`;
  }
  if (diffMs >= 0 && diffMs < 86_400_000) {
    return `${Math.floor(diffMs / 3_600_000)} giờ trước`;
  }
  return date.toLocaleString("vi-VN", {
    hour: "2-digit",
    minute: "2-digit",
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  });
}

/**
 * Interactive header notification bell connected to `/api/v1/notifications`.
 * Supports full message reading, read-state updates, and deep-link navigation
 * directly to the target resource that emitted the notification.
 *
 * @author @Sonsiunhan
 */
export function NotificationBell({
  role,
  previewMode = false,
}: NotificationBellProps) {
  const router = useRouter();
  const containerRef = useRef<HTMLDivElement | null>(null);

  const [open, setOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [items, setItems] = useState<NotificationItem[]>([]);
  const [selectedItem, setSelectedItem] = useState<NotificationItem | null>(
    null
  );
  const [loading, setLoading] = useState(false);
  const [busyAll, setBusyAll] = useState(false);
  const [error, setError] = useState("");

  const loadUnreadCount = useCallback(async () => {
    if (previewMode || !getAccessToken()) {
      return;
    }
    try {
      const res = await apiClient.get<UnreadCountResponse>(
        "/notifications/unread-count"
      );
      setUnreadCount(Math.max(0, res.unreadCount ?? 0));
    } catch {
      // Keep previous badge silently on transient polling errors
    }
  }, [previewMode]);

  const loadNotifications = useCallback(async () => {
    if (previewMode || !getAccessToken()) {
      return;
    }
    setLoading(true);
    setError("");
    try {
      const page = await apiClient.get<PageResponse<NotificationItem>>(
        "/notifications?page=0&size=20"
      );
      const list = page.items ?? [];
      setItems(list);
      const unreadInPage = list.filter((n) => !n.read).length;
      if (page.totalElements <= list.length) {
        setUnreadCount(unreadInPage);
      } else {
        void loadUnreadCount();
      }
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Không thể tải danh sách thông báo."
      );
    } finally {
      setLoading(false);
    }
  }, [previewMode, loadUnreadCount]);

  useEffect(() => {
    if (previewMode || !getAccessToken()) {
      return;
    }
    let active = true;
    const poll = () => {
      if (!getAccessToken()) {
        return;
      }
      void apiClient
        .get<UnreadCountResponse>("/notifications/unread-count")
        .then((res) => {
          if (active) {
            setUnreadCount(Math.max(0, res.unreadCount ?? 0));
          }
        })
        .catch(() => {});
    };
    poll();
    const timer = window.setInterval(poll, POLL_INTERVAL_MS);
    window.addEventListener("focus", poll);
    return () => {
      active = false;
      window.clearInterval(timer);
      window.removeEventListener("focus", poll);
    };
  }, [previewMode]);

  useEffect(() => {
    if (!open) {
      return;
    }
    const handlePointerDown = (event: MouseEvent) => {
      if (
        containerRef.current &&
        !containerRef.current.contains(event.target as Node)
      ) {
        setOpen(false);
        setSelectedItem(null);
      }
    };
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        if (selectedItem) {
          setSelectedItem(null);
        } else {
          setOpen(false);
        }
      }
    };
    document.addEventListener("mousedown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("mousedown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [open, selectedItem]);

  const handleToggle = () => {
    if (previewMode) {
      return;
    }
    const next = !open;
    setOpen(next);
    setSelectedItem(null);
    if (next) {
      void loadNotifications();
    }
  };

  const markSingleRead = async (item: NotificationItem) => {
    if (item.read) return;
    setItems((prev) =>
      prev.map((entry) =>
        entry.id === item.id ? { ...entry, read: true } : entry
      )
    );
    setUnreadCount((prev) => Math.max(0, prev - 1));
    try {
      await apiClient.patch<NotificationItem>(`/notifications/${item.id}/read`);
    } catch {
      void loadNotifications();
    }
  };

  const handleOpenAndNavigate = async (item: NotificationItem) => {
    await markSingleRead(item);
    const target = resolveNotificationRoute(item, role);
    if (target) {
      setOpen(false);
      setSelectedItem(null);
      router.push(target);
    } else {
      setSelectedItem({ ...item, read: true });
    }
  };

  const handleReadFull = async (item: NotificationItem) => {
    await markSingleRead(item);
    setSelectedItem({ ...item, read: true });
  };

  const handleMarkAllRead = async () => {
    if (busyAll || unreadCount === 0) {
      return;
    }
    setBusyAll(true);
    setError("");
    try {
      await apiClient.patch<{ updatedCount: number }>(
        "/notifications/read-all"
      );
      setItems((prev) => prev.map((entry) => ({ ...entry, read: true })));
      setUnreadCount(0);
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Không thể đánh dấu tất cả thông báo là đã đọc."
      );
    } finally {
      setBusyAll(false);
    }
  };

  const badgeText = unreadCount > 99 ? "99+" : String(unreadCount);
  const selectedTarget = selectedItem
    ? resolveNotificationRoute(selectedItem, role)
    : null;

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        onClick={handleToggle}
        title={
          unreadCount > 0 ? `Thông báo (${unreadCount} chưa đọc)` : "Thông báo"
        }
        aria-label="Thông báo"
        aria-expanded={open}
        aria-haspopup="dialog"
        className="relative inline-flex h-9 w-9 cursor-pointer items-center justify-center rounded-full bg-background/80 text-ocean transition-all duration-200 hover:bg-ocean-soft"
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
        {previewMode ? (
          <span className="absolute top-1.5 right-2 h-2 w-2 rounded-full bg-primary ring-2 ring-white" />
        ) : unreadCount > 0 ? (
          <span
            aria-label={`${unreadCount} thông báo chưa đọc`}
            className="absolute -top-1 -right-1 flex h-4.5 min-w-4.5 items-center justify-center rounded-full bg-primary px-1 text-[10px] font-bold text-primary-foreground ring-2 ring-white"
          >
            {badgeText}
          </span>
        ) : null}
      </button>

      {open && (
        <div
          role="dialog"
          aria-label="Danh sách thông báo"
          className="animate-pop-in absolute right-0 z-50 mt-2.5 w-84 overflow-hidden rounded-2xl border border-border bg-surface shadow-[0_18px_48px_rgba(19,73,121,0.18)] sm:w-[26rem]"
        >
          <div className="flex items-center justify-between gap-2 border-b border-border bg-surface-muted/70 px-4 py-3">
            <div className="flex items-center gap-2">
              {selectedItem && (
                <button
                  type="button"
                  onClick={() => setSelectedItem(null)}
                  className="cursor-pointer rounded-full px-2 py-0.5 text-xs font-semibold text-ocean hover:bg-ocean-soft"
                >
                  ←
                </button>
              )}
              <h2 className="text-sm font-bold text-ocean-dark">
                {selectedItem ? "Chi tiết thông báo" : "Thông báo"}
              </h2>
              {!selectedItem && unreadCount > 0 && (
                <span className="rounded-full bg-primary-soft px-2 py-0.5 text-[11px] font-semibold text-primary-soft-foreground">
                  {unreadCount} mới
                </span>
              )}
            </div>
            {!selectedItem && (
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => void loadNotifications()}
                  disabled={loading}
                  className="cursor-pointer text-xs font-medium text-muted transition-colors hover:text-ocean disabled:opacity-50"
                >
                  Làm mới
                </button>
                {unreadCount > 0 && (
                  <button
                    type="button"
                    onClick={() => void handleMarkAllRead()}
                    disabled={busyAll}
                    className="cursor-pointer text-xs font-semibold text-ocean transition-colors hover:text-ocean-dark disabled:opacity-50"
                  >
                    Đọc tất cả
                  </button>
                )}
              </div>
            )}
          </div>

          {selectedItem ? (
            <div className="animate-fade-up space-y-4 p-4">
              <div>
                <h3 className="text-sm font-bold text-ocean-dark">
                  {selectedItem.title}
                </h3>
                <p className="mt-1 text-[11px] text-muted">
                  {formatNotificationTime(selectedItem.createdAt)} ·{" "}
                  {selectedItem.channel === "BOTH"
                    ? "Trong ứng dụng & Email"
                    : selectedItem.channel === "EMAIL"
                      ? "Email"
                      : "Trong ứng dụng"}
                </p>
              </div>
              <p className="rounded-xl bg-surface-muted p-3.5 text-xs leading-relaxed whitespace-pre-line text-foreground">
                {selectedItem.content}
              </p>
              <div className="flex items-center justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setSelectedItem(null)}
                  className="cursor-pointer rounded-full border border-border px-3.5 py-1.5 text-xs font-medium text-muted transition-colors hover:bg-ocean-soft hover:text-ocean"
                >
                  Quay lại
                </button>
                {selectedTarget && (
                  <button
                    type="button"
                    onClick={() => {
                      setOpen(false);
                      setSelectedItem(null);
                      router.push(selectedTarget);
                    }}
                    className="cursor-pointer rounded-full bg-ocean px-4 py-1.5 text-xs font-semibold text-white transition-colors hover:bg-ocean-dark"
                  >
                    Đi tới mục liên quan →
                  </button>
                )}
              </div>
            </div>
          ) : (
            <div className="max-h-96 divide-y divide-border/70 overflow-y-auto">
              {error && (
                <p
                  role="alert"
                  className="bg-red-50 px-4 py-3 text-xs text-red-700"
                >
                  {error}
                </p>
              )}

              {loading && items.length === 0 ? (
                <div className="space-y-2.5 p-4">
                  <div className="h-14 animate-pulse rounded-xl bg-ocean-soft/50" />
                  <div className="h-14 animate-pulse rounded-xl bg-ocean-soft/40" />
                </div>
              ) : items.length === 0 ? (
                <div className="px-4 py-8 text-center text-sm text-muted">
                  Chưa có thông báo nào.
                </div>
              ) : (
                items.map((item) => (
                  <div
                    key={item.id}
                    className={`flex flex-col gap-1.5 px-4 py-3 transition-colors hover:bg-ocean-soft/35 ${
                      item.read ? "bg-surface" : "bg-primary-soft/25"
                    }`}
                  >
                    <button
                      type="button"
                      onClick={() => void handleOpenAndNavigate(item)}
                      className="flex w-full cursor-pointer flex-col gap-1 text-left"
                    >
                      <div className="flex items-start justify-between gap-2">
                        <span className="text-xs font-semibold text-ocean-dark">
                          {item.title}
                        </span>
                        {!item.read && (
                          <span
                            aria-label="Chưa đọc"
                            className="mt-1 h-2 w-2 shrink-0 rounded-full bg-primary"
                          />
                        )}
                      </div>
                      <p className="text-xs leading-relaxed text-muted">
                        {item.content}
                      </p>
                    </button>
                    <div className="flex items-center justify-between text-[11px] text-muted/80">
                      <span>{formatNotificationTime(item.createdAt)}</span>
                      <div className="flex items-center gap-3">
                        <button
                          type="button"
                          onClick={() => void handleReadFull(item)}
                          className="cursor-pointer font-medium text-ocean hover:underline"
                        >
                          Đọc chi tiết
                        </button>
                        {resolveNotificationRoute(item, role) && (
                          <button
                            type="button"
                            onClick={() => void handleOpenAndNavigate(item)}
                            className="cursor-pointer font-semibold text-ocean-dark hover:underline"
                          >
                            Mở →
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                ))
              )}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
