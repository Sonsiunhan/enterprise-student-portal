import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { apiClient } from "@/lib/api-client";
import Page from "../page";

afterEach(() => {
  vi.restoreAllMocks();
});

describe("EnterpriseAcceptancesPage (MANH-04 / UC10)", () => {
  it("loads requirements, fetches submissions for milestone, and downloads file", async () => {
    const openSpy = vi.spyOn(window, "open").mockImplementation(() => null);

    const getSpy = vi
      .spyOn(apiClient, "get")
      .mockResolvedValueOnce({
        items: [
          {
            id: 1,
            title: "Hệ thống đối soát AI",
            domainTag: "AI",
            status: "PUBLISHED",
            milestones: [
              {
                id: 10,
                title: "Mốc 1 - Thiết kế",
                deliverableDescription: "SRS",
                orderIndex: 1,
                dueOffsetDays: 14,
              },
            ],
          },
        ],
        page: 0,
        size: 100,
        totalElements: 1,
        totalPages: 1,
        hasNext: false,
      })
      .mockResolvedValueOnce([
        {
          groupName: "Nhóm 4 - OOAD",
          submission: {
            id: 501,
            groupId: 20,
            assignmentMilestoneId: 30,
            versionNumber: 2,
            fileId: 88,
            originalFilename: "san-pham-v2.zip",
            contentType: "application/zip",
            sizeBytes: 204800,
            sha256Hash: "abcdef1234567890abcdef",
            submittedByUserId: 5,
            submittedByName: "Nguyễn Văn SV",
            note: "Đã hoàn thiện API và giao diện",
            submittedAt: "2026-12-23T10:00:00Z",
          },
          acceptance: null,
        },
      ])
      .mockResolvedValueOnce({
        downloadUrl: "http://minio.local/download/san-pham-v2.zip",
        fileId: 88,
        originalFilename: "san-pham-v2.zip",
        contentType: "application/zip",
        sizeBytes: 204800,
        sha256Hash: "abcdef1234567890abcdef",
        expiresInSeconds: 300,
      });

    render(<Page />);

    expect(await screen.findByText("Nhóm 4 - OOAD")).toBeInTheDocument();
    expect(screen.getByText("v2")).toBeInTheDocument();
    expect(screen.getByText("san-pham-v2.zip")).toBeInTheDocument();
    expect(
      screen.getByText(/Đã hoàn thiện API và giao diện/)
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Tải tệp sản phẩm" }));

    await waitFor(() => {
      expect(getSpy).toHaveBeenCalledWith("/files/88/download-url");
      expect(openSpy).toHaveBeenCalledWith(
        "http://minio.local/download/san-pham-v2.zip",
        "_blank",
        "noopener,noreferrer"
      );
    });
  });

  it("opens acceptance drawer and saves practical feedback and status (MANH-05)", async () => {
    vi.spyOn(apiClient, "get")
      .mockResolvedValueOnce({
        items: [
          {
            id: 1,
            title: "Hệ thống đối soát AI",
            domainTag: "AI",
            status: "PUBLISHED",
            milestones: [
              {
                id: 10,
                title: "Mốc 1",
                deliverableDescription: "SRS",
                orderIndex: 1,
                dueOffsetDays: 14,
              },
            ],
          },
        ],
        page: 0,
        size: 100,
        totalElements: 1,
        totalPages: 1,
        hasNext: false,
      })
      .mockResolvedValueOnce([
        {
          groupName: "Nhóm 4 - OOAD",
          submission: {
            id: 501,
            groupId: 20,
            assignmentMilestoneId: 30,
            versionNumber: 2,
            fileId: 88,
            originalFilename: "san-pham-v2.zip",
            contentType: "application/zip",
            sizeBytes: 204800,
            sha256Hash: "abcdef1234567890abcdef",
            submittedByUserId: 5,
            submittedByName: "Nguyễn Văn SV",
            note: "Bản nộp v2",
            submittedAt: "2026-12-23T10:00:00Z",
          },
          acceptance: null,
        },
      ]);

    const postSpy = vi.spyOn(apiClient, "post").mockResolvedValueOnce({
      id: 77,
      submissionId: 501,
      versionNumber: 2,
      status: "NEEDS_REVISION",
      feedback: "Bổ sung hướng dẫn chạy thử.",
      evaluatedAt: "2026-12-23T11:00:00Z",
    });

    render(<Page />);

    fireEvent.click(await screen.findByRole("button", { name: "Nghiệm thu" }));
    expect(await screen.findByRole("dialog")).toBeInTheDocument();

    fireEvent.click(screen.getByLabelText("Cần chỉnh sửa"));
    fireEvent.change(
      screen.getByLabelText(
        (s) => s.replace("*", "").trim() === "Góp ý thực tiễn"
      ),
      { target: { value: "Bổ sung hướng dẫn chạy thử." } }
    );

    fireEvent.click(screen.getByRole("button", { name: "Lưu nghiệm thu" }));

    await waitFor(() => {
      expect(postSpy).toHaveBeenCalledWith(
        "/enterprise/submissions/501/acceptance",
        {
          status: "NEEDS_REVISION",
          feedback: "Bổ sung hướng dẫn chạy thử.",
        }
      );
      expect(screen.getByText("Cần chỉnh sửa")).toBeInTheDocument();
      expect(
        screen.getByText("Bổ sung hướng dẫn chạy thử.")
      ).toBeInTheDocument();
    });
  });
});
