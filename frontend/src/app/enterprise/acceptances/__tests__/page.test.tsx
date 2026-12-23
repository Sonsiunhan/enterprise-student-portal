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
});
