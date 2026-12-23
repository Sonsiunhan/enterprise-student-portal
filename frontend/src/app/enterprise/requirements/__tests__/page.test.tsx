import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { apiClient } from "@/lib/api-client";
import Page from "../page";
import type { EnterpriseRequirement } from "../requirements";

afterEach(() => {
  vi.restoreAllMocks();
});

const SAMPLE_REQUIREMENTS: EnterpriseRequirement[] = [
  {
    id: 1,
    enterpriseId: 10,
    companyName: "ACME",
    title: "Hệ thống đối soát hóa đơn AI",
    objective: "Tự động hóa đối soát",
    description: "Chi tiết bài toán",
    domainTag: "AI & Dữ liệu",
    techStack: "Python, Next.js",
    status: "DRAFT",
    registrationDeadline: "2027-02-01T00:00:00Z",
    overallDeadline: "2027-05-01T00:00:00Z",
    hasReceptions: false,
    receptionCount: 0,
    milestones: [
      {
        id: 11,
        title: "Mốc 1",
        deliverableDescription: "SRS",
        orderIndex: 1,
        dueOffsetDays: 14,
      },
    ],
    createdAt: "2026-12-20T00:00:00Z",
    updatedAt: "2026-12-20T00:00:00Z",
  },
  {
    id: 2,
    enterpriseId: 10,
    companyName: "ACME",
    title: "Cổng theo dõi thực tập sinh",
    objective: "Quản lý thực tập",
    description: "Chi tiết bài toán 2",
    domainTag: "Ứng dụng Web",
    techStack: "Spring Boot, React",
    status: "PUBLISHED",
    registrationDeadline: "2027-02-15T00:00:00Z",
    overallDeadline: "2027-06-01T00:00:00Z",
    hasReceptions: true,
    receptionCount: 2,
    milestones: [],
    createdAt: "2026-12-21T00:00:00Z",
    updatedAt: "2026-12-21T00:00:00Z",
  },
];

describe("EnterpriseRequirementsPage (MANH-02 / UC09)", () => {
  it("loads requirements, disables delete when received, and filters by status", async () => {
    const getSpy = vi.spyOn(apiClient, "get").mockResolvedValue({
      items: SAMPLE_REQUIREMENTS,
      page: 0,
      size: 12,
      totalElements: 2,
      totalPages: 1,
      hasNext: false,
    });

    render(<Page />);

    expect(
      await screen.findByText("Hệ thống đối soát hóa đơn AI")
    ).toBeInTheDocument();
    expect(screen.getByText("Cổng theo dõi thực tập sinh")).toBeInTheDocument();

    const deleteButtons = screen.getAllByRole("button", { name: "Xóa" });
    expect(deleteButtons[0]).not.toBeDisabled();
    expect(deleteButtons[1]).toBeDisabled();

    fireEvent.click(screen.getByRole("tab", { name: "Đang công khai" }));
    await waitFor(() => {
      expect(getSpy).toHaveBeenLastCalledWith(
        "/enterprise/requirements?status=PUBLISHED&page=0&size=12"
      );
    });
  });

  it("publishes a draft requirement after confirmation", async () => {
    vi.spyOn(apiClient, "get").mockResolvedValue({
      items: [SAMPLE_REQUIREMENTS[0]],
      page: 0,
      size: 12,
      totalElements: 1,
      totalPages: 1,
      hasNext: false,
    });
    const patchSpy = vi
      .spyOn(apiClient, "patch")
      .mockResolvedValue({ ...SAMPLE_REQUIREMENTS[0], status: "PUBLISHED" });

    render(<Page />);

    const publishBtn = await screen.findByRole("button", { name: "Công khai" });
    fireEvent.click(publishBtn);

    const dialog = await screen.findByRole("dialog");
    expect(dialog).toHaveTextContent("Công khai yêu cầu dự án");
    fireEvent.click(
      screen.getAllByRole("button", { name: "Công khai" }).at(-1)!
    );

    await waitFor(() => {
      expect(patchSpy).toHaveBeenCalledWith(
        "/enterprise/requirements/1/status",
        { status: "PUBLISHED" }
      );
    });
  });

  it("deletes an unreceived requirement after confirmation", async () => {
    vi.spyOn(apiClient, "get").mockResolvedValue({
      items: [SAMPLE_REQUIREMENTS[0]],
      page: 0,
      size: 12,
      totalElements: 1,
      totalPages: 1,
      hasNext: false,
    });
    const deleteSpy = vi
      .spyOn(apiClient, "delete")
      .mockResolvedValue(undefined);

    render(<Page />);

    fireEvent.click(await screen.findByRole("button", { name: "Xóa" }));
    const dialog = await screen.findByRole("dialog");
    expect(dialog).toHaveTextContent("Xóa yêu cầu dự án");
    fireEvent.click(screen.getAllByRole("button", { name: "Xóa" }).at(-1)!);

    await waitFor(() => {
      expect(deleteSpy).toHaveBeenCalledWith("/enterprise/requirements/1");
    });
  });
});
