import {
  act,
  fireEvent,
  render,
  screen,
  waitFor,
} from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { apiClient } from "@/lib/api-client";
import type { AuthUser } from "@/types/api";
import Page from "../page";
import * as stompClient from "../stomp-client";

const authState: { user: AuthUser } = {
  user: {
    id: 10,
    email: "dn@acme.vn",
    fullName: "Đại diện ACME",
    phone: null,
    role: "ENTERPRISE",
    status: "ACTIVE",
    permissions: ["DISCUSSION_PARTICIPATE"],
  },
};

vi.mock("@/contexts/auth-context", () => ({
  useAuth: () => ({
    user: authState.user,
    isLoading: false,
  }),
}));

afterEach(() => {
  vi.restoreAllMocks();
  authState.user = {
    id: 10,
    email: "dn@acme.vn",
    fullName: "Đại diện ACME",
    phone: null,
    role: "ENTERPRISE",
    status: "ACTIVE",
    permissions: ["DISCUSSION_PARTICIPATE"],
  };
});

describe("DiscussionsPage (MANH-06 & MANH-07 / UC15)", () => {
  it("opens a role-scoped channel, loads comments, and posts a new comment", async () => {
    vi.spyOn(stompClient, "subscribeChannelRealtime").mockReturnValue(() => {});

    vi.spyOn(apiClient, "get")
      .mockResolvedValueOnce({
        items: [{ id: 5, title: "Yêu cầu AI đối soát" }],
        page: 0,
        size: 20,
        totalElements: 1,
        totalPages: 1,
        hasNext: false,
      })
      .mockResolvedValueOnce([])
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

    const channelSelect = screen.getByLabelText("Loại kênh");
    expect(channelSelect).toHaveTextContent("Box Giảng viên – Doanh nghiệp");
    expect(channelSelect).toHaveTextContent("Hỏi đáp đề tài (DN – GV – SV)");
    expect(channelSelect).not.toHaveTextContent("Kênh nội bộ nhóm");

    fireEvent.click(await screen.findByText("Yêu cầu AI đối soát"));

    expect(
      await screen.findByText("Chào doanh nghiệp, nhóm đã bắt đầu phân tích.")
    ).toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "Ẩn bình luận" })
    ).not.toBeInTheDocument();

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

  it("receives realtime WebSocket comment and allows lecturer moderation (MANH-07)", async () => {
    authState.user = {
      id: 2,
      email: "gv@uet.vnu.edu.vn",
      fullName: "TS. Lê Giảng Viên",
      phone: null,
      role: "LECTURER",
      status: "ACTIVE",
      permissions: ["DISCUSSION_PARTICIPATE", "DISCUSSION_MODERATE"],
    };

    let capturedOnEvent:
      ((event: stompClient.DiscussionCommentEvent) => void) | null = null;
    vi.spyOn(stompClient, "subscribeChannelRealtime").mockImplementation(
      ({ onEvent, onStatusChange }) => {
        capturedOnEvent = onEvent;
        onStatusChange?.("connected");
        return () => {};
      }
    );

    vi.spyOn(apiClient, "get")
      .mockResolvedValueOnce([
        { requirementId: 5, requirementTitle: "Đề tài AI" },
      ])
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce({
        items: [],
        page: 0,
        size: 100,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
      });

    vi.spyOn(apiClient, "post").mockResolvedValueOnce({
      id: 30,
      channelType: "ENTERPRISE_LECTURER",
      requirementId: 5,
      assignmentId: null,
      groupId: null,
      title: "Kênh Đề tài AI",
      createdAt: "2026-12-23T08:00:00Z",
    });

    const patchSpy = vi.spyOn(apiClient, "patch").mockResolvedValueOnce({
      id: 201,
      channelId: 30,
      sequenceNumber: 1,
      authorUserId: 99,
      authorName: "Sinh viên A",
      authorRole: "STUDENT",
      content: "[Bình luận đã bị ẩn bởi kiểm duyệt viên]",
      deleted: true,
      moderatedByUserId: 2,
      moderatedByName: "TS. Lê Giảng Viên",
      moderationReason: "Nội dung không phù hợp",
      moderatedAt: "2026-12-23T10:01:00Z",
      createdAt: "2026-12-23T10:00:00Z",
    });

    render(<Page />);

    fireEvent.click(await screen.findByText("Đề tài AI"));
    expect(await screen.findByText("Trực tuyến")).toBeInTheDocument();

    // Simulate incoming WebSocket COMMENT_CREATED event
    act(() => {
      capturedOnEvent?.({
        eventId: "evt-1",
        eventType: "COMMENT_CREATED",
        channelId: 30,
        occurredAt: "2026-12-23T10:00:00Z",
        comment: {
          id: 201,
          channelId: 30,
          sequenceNumber: 1,
          authorUserId: 99,
          authorName: "Sinh viên A",
          authorRole: "STUDENT",
          content: "Tin nhắn thời gian thực từ WebSocket",
          deleted: false,
          moderatedByUserId: null,
          moderatedByName: null,
          moderationReason: null,
          moderatedAt: null,
          createdAt: "2026-12-23T10:00:00Z",
        },
      });
    });

    expect(
      await screen.findByText("Tin nhắn thời gian thực từ WebSocket")
    ).toBeInTheDocument();

    // Lecturer clicks moderate button
    fireEvent.click(screen.getByRole("button", { name: "Ẩn bình luận" }));
    expect(await screen.findByRole("dialog")).toBeInTheDocument();

    fireEvent.change(
      screen.getByLabelText(
        (s) => s.replace("*", "").trim() === "Lý do kiểm duyệt"
      ),
      { target: { value: "Nội dung không phù hợp" } }
    );
    fireEvent.click(screen.getByRole("button", { name: "Xác nhận ẩn" }));

    await waitFor(() => {
      expect(patchSpy).toHaveBeenCalledWith(
        "/discussions/comments/201/moderate",
        { reason: "Nội dung không phù hợp" }
      );
      expect(
        screen.getByText("[Bình luận đã bị ẩn bởi kiểm duyệt viên]")
      ).toBeInTheDocument();
    });
  });
});
