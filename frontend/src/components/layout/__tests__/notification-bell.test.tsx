import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { NotificationBell } from "../notification-bell";

const pushMock = vi.fn();
const getMock = vi.fn();
const patchMock = vi.fn();
let mockToken: string | null = "test-jwt";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: pushMock }),
}));

vi.mock("@/lib/token-storage", () => ({
  getAccessToken: () => mockToken,
}));

vi.mock("@/lib/api-client", () => ({
  ApiClientError: class extends Error {},
  apiClient: {
    get: (...args: unknown[]) => getMock(...args),
    patch: (...args: unknown[]) => patchMock(...args),
  },
}));

describe("NotificationBell", () => {
  beforeEach(() => {
    mockToken = "test-jwt";
    pushMock.mockReset();
    getMock.mockReset();
    patchMock.mockReset();
  });

  it("loads unread count, opens notification list, marks single item read and navigates", async () => {
    getMock.mockResolvedValueOnce({ unreadCount: 2 }).mockResolvedValueOnce({
      items: [
        {
          id: 10,
          eventId: "evt-1",
          eventType: "SUBMISSION_UPLOADED",
          channel: "BOTH",
          title: "Nhóm FinGuard đã nộp bài",
          content: "Phiên bản v1 vừa được tải lên hệ thống.",
          referenceType: "SUBMISSION",
          referenceId: 5,
          status: "SENT",
          read: false,
          readAt: null,
          sentAt: "2026-12-24T05:00:00Z",
          createdAt: "2026-12-24T05:00:00Z",
        },
        {
          id: 11,
          eventId: "evt-2",
          eventType: "REQUIREMENT_REVIEWED",
          channel: "IN_APP",
          title: "Yêu cầu đã cập nhật",
          content: "Doanh nghiệp vừa điều chỉnh mốc dự án.",
          referenceType: "REQUIREMENT",
          referenceId: 7,
          status: "SENT",
          read: false,
          readAt: null,
          sentAt: "2026-12-24T04:00:00Z",
          createdAt: "2026-12-24T04:00:00Z",
        },
      ],
      totalElements: 2,
    });
    patchMock.mockResolvedValue({ id: 10, read: true });

    render(<NotificationBell role="LECTURER" />);

    await waitFor(() => {
      expect(screen.getByText("2")).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole("button", { name: "Thông báo" }));

    await waitFor(() => {
      expect(screen.getByText("Nhóm FinGuard đã nộp bài")).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText("Nhóm FinGuard đã nộp bài"));

    await waitFor(() => {
      expect(patchMock).toHaveBeenCalledWith("/notifications/10/read");
      expect(pushMock).toHaveBeenCalledWith("/lecturer/grading?highlight=5");
    });
  });

  it("marks all notifications as read when clicking Đọc tất cả", async () => {
    getMock.mockResolvedValueOnce({ unreadCount: 1 }).mockResolvedValueOnce({
      items: [
        {
          id: 20,
          eventId: "evt-3",
          eventType: "GRADE_PUBLISHED",
          channel: "IN_APP",
          title: "Công bố điểm",
          content: "Giảng viên đã công bố điểm Mốc 1.",
          referenceType: "EVALUATION",
          referenceId: 3,
          status: "SENT",
          read: false,
          readAt: null,
          sentAt: "2026-12-24T05:00:00Z",
          createdAt: "2026-12-24T05:00:00Z",
        },
      ],
      totalElements: 1,
    });
    patchMock.mockResolvedValue({ updatedCount: 1 });

    render(<NotificationBell role="STUDENT" />);

    await waitFor(() => {
      expect(screen.getByText("1")).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole("button", { name: "Thông báo" }));

    await waitFor(() => {
      expect(screen.getByText("Đọc tất cả")).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText("Đọc tất cả"));

    await waitFor(() => {
      expect(patchMock).toHaveBeenCalledWith("/notifications/read-all");
      expect(screen.queryByText("Đọc tất cả")).not.toBeInTheDocument();
    });
  });
});
