import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { apiClient } from "@/lib/api-client";
import Page from "../page";

vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => ({
    user: {
      id: 10,
      email: "dn@acme.vn",
      fullName: "Đại diện ACME",
      phone: null,
      role: "ENTERPRISE",
      status: "ACTIVE",
      permissions: ["DISCUSSION_PARTICIPATE"],
    },
    isLoading: false,
  }),
}));

afterEach(() => {
  vi.restoreAllMocks();
});

describe("DiscussionsPage (MANH-06 / UC15)", () => {
  it("opens a role-scoped channel, loads comments, and posts a new comment", async () => {
    vi.spyOn(apiClient, "get")
      .mockResolvedValueOnce({
        items: [{ id: 5, title: "Yêu cầu AI đối soát" }],
        page: 0,
        size: 20,
        totalElements: 1,
        totalPages: 1,
        hasNext: false,
      })
      .mockResolvedValueOnce({
        items: [
          {
            id: 101,
            channelId: 20,
            sequenceNumber: 1,
            authorUserId: 2,
            authorName: "TS. Lê Giảng Viên",
            authorRole: "LECTURER",
            content: "Chào doanh nghiệp, nhóm đã bắt đầu phân tích.",
            deleted: false,
            moderatedByUserId: null,
            moderatedByName: null,
            moderationReason: null,
            moderatedAt: null,
            createdAt: "2026-12-23T09:00:00Z",
          },
        ],
        page: 0,
        size: 100,
        totalElements: 1,
        totalPages: 1,
        hasNext: false,
      });

    const postSpy = vi
      .spyOn(apiClient, "post")
      .mockResolvedValueOnce({
        id: 20,
        channelType: "ENTERPRISE_LECTURER",
        requirementId: 5,
        assignmentId: null,
        groupId: null,
        title: "Trao đổi GV-DN · Yêu cầu AI đối soát",
        createdAt: "2026-12-23T08:00:00Z",
      })
      .mockResolvedValueOnce({
        id: 102,
        channelId: 20,
        sequenceNumber: 2,
        authorUserId: 10,
        authorName: "Đại diện ACME",
        authorRole: "ENTERPRISE",
        content: "Cảm ơn thầy, doanh nghiệp sẽ gửi thêm dữ liệu mẫu.",
        deleted: false,
        moderatedByUserId: null,
        moderatedByName: null,
        moderationReason: null,
        moderatedAt: null,
        createdAt: "2026-12-23T09:05:00Z",
      });

    render(<Page />);

    // Enterprise only sees ENTERPRISE_LECTURER and PROJECT_TRILATERAL options
    const channelSelect = screen.getByLabelText("Loại kênh");
    expect(channelSelect).toHaveTextContent("Box Giảng viên – Doanh nghiệp");
    expect(channelSelect).toHaveTextContent("Hỏi đáp đề tài (DN – GV – SV)");
    expect(channelSelect).not.toHaveTextContent("Kênh nội bộ nhóm");

    // Open suggested channel
    fireEvent.click(await screen.findByText("Yêu cầu AI đối soát"));

    expect(
      await screen.findByText("Chào doanh nghiệp, nhóm đã bắt đầu phân tích.")
    ).toBeInTheDocument();

    // Post a new comment
    fireEvent.change(screen.getByLabelText("Nội dung bình luận"), {
      target: {
        value: "Cảm ơn thầy, doanh nghiệp sẽ gửi thêm dữ liệu mẫu.",
      },
    });
    fireEvent.click(screen.getByRole("button", { name: "Gửi bình luận" }));

    await waitFor(() => {
      expect(postSpy).toHaveBeenCalledWith(
        "/discussions/channels/20/comments",
        {
          content: "Cảm ơn thầy, doanh nghiệp sẽ gửi thêm dữ liệu mẫu.",
        }
      );
      expect(
        screen.getByText("Cảm ơn thầy, doanh nghiệp sẽ gửi thêm dữ liệu mẫu.")
      ).toBeInTheDocument();
    });
  });
});
